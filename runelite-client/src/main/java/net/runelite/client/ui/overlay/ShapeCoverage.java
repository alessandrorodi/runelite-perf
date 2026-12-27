/*
 * Copyright (c) 2026, RuneLite Perf contributors
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.client.ui.overlay;

import java.awt.Rectangle;
import java.awt.geom.PathIterator;
import java.util.Arrays;

/**
 * Computes how much of each pixel is covered by a shape made of straight lines.
 *
 * <p>This samples the same points as the antialiasing rasterizer of Java 11, with the same rounding, and gives the
 * same coverage for shapes which are not clipped. Each pixel has 8 rows of 256 samples.
 *
 * <p>In most rows of pixels, no edge starts, ends or crosses another one. Such edges are handled one at a time, for
 * all 8 rows at once. Only the pixels at an edge are visited individually, because the coverage doesn't change between
 * them.
 */
class ShapeCoverage
{
	private static final int ROW_BITS = 3;
	private static final int ROWS = 1 << ROW_BITS;
	private static final int SAMPLE_BITS = 8;
	private static final int SAMPLES = 1 << SAMPLE_BITS;
	private static final int FULL = ROWS * SAMPLES;

	private static final int FRACTION_BITS = 31;
	private static final int MAX_COORDINATE = 1 << 14;
	private static final int MIN_CAPACITY = 8;
	private static final int MAX_CAPACITY = 64;

	private final double[] coords = new double[6];
	private double[] lines = new double[256]; // x1, y1, x2, y2
	private int linesLength;
	private boolean evenOdd;
	private double startX, startY, lastX, lastY; // of the current line strip
	private double left, top, right, bottom;

	private int minX, minY, maxX, maxY; // in pixels, max is exclusive

	// Edges, with x in fixed point samples relative to minX, and rows relative to minY
	private int edgeCount;
	private long[] edgeX = new long[64]; // at the first row
	private long[] edgeStep = new long[64]; // per row
	private int[] edgeFrom = new int[64];
	private int[] edgeTo = new int[64]; // exclusive
	private int[] edgeWinding = new int[64]; // 1 or -1

	// Edges in each row of pixels, sorted by x at its first row of samples
	private int capacity; // per row, small because these arrays should stay in the CPU cache
	private int[] counts = new int[0];
	private boolean[] mixed = new boolean[0]; // whether some of the edges only cross a part of the row
	private int[] rowEdges = new int[0];
	private long[] rowX = new long[0];

	// Edges in the rows of samples which are currently added, sorted by x
	private final int[] activeEdges = new int[MAX_CAPACITY];
	private final long[] activeX = new long[MAX_CAPACITY];

	private int[] deltas = new int[0]; // change of the coverage at each pixel of the current row
	private long[] touched = new long[0]; // pixels which have a delta

	private final PixelCoverage coverage = new PixelCoverage();
	private boolean computed;

	/**
	 * @return false if the shape is not supported
	 */
	boolean load(PathIterator path)
	{
		begin(path.getWindingRule());
		for (; !path.isDone(); path.next())
		{
			final int type = path.currentSegment(coords);
			if (type != PathIterator.SEG_MOVETO && type != PathIterator.SEG_LINETO && type != PathIterator.SEG_CLOSE)
			{
				return false; // a curve
			}
			addSegment(type, coords[0], coords[1]);
		}
		return end();
	}

	/**
	 * Start a shape. Its segments are added next, and then {@link #end()} is called.
	 */
	void begin(int windingRule)
	{
		linesLength = 0;
		evenOdd = windingRule == PathIterator.WIND_EVEN_ODD;
		startX = startY = lastX = lastY = 0;
		left = top = Double.MAX_VALUE;
		right = bottom = -Double.MAX_VALUE;
	}

	void addSegment(int type, double x, double y)
	{
		if (type == PathIterator.SEG_CLOSE)
		{
			addLine(lastX, lastY, startX, startY);
			lastX = startX;
			lastY = startY;
			return;
		}

		if (type == PathIterator.SEG_MOVETO)
		{
			addLine(lastX, lastY, startX, startY);
			startX = x;
			startY = y;
		}
		else
		{
			addLine(lastX, lastY, x, y);
		}
		lastX = x;
		lastY = y;
		left = Math.min(left, x);
		top = Math.min(top, y);
		right = Math.max(right, x);
		bottom = Math.max(bottom, y);
	}

	/**
	 * @return false if the shape is not supported
	 */
	boolean end()
	{
		addLine(lastX, lastY, startX, startY);

		// also false for NaN, and if there are no points
		if (!(left <= right && left >= -MAX_COORDINATE && top >= -MAX_COORDINATE
			&& right <= MAX_COORDINATE && bottom <= MAX_COORDINATE))
		{
			return false;
		}

		minX = (int) Math.floor(left);
		minY = (int) Math.floor(top);
		maxX = (int) Math.ceil(right) + 1;
		maxY = (int) Math.ceil(bottom) + 1;

		createEdges();
		for (capacity = MIN_CAPACITY; capacity <= MAX_CAPACITY; capacity *= 2)
		{
			if (sortEdges())
			{
				coverage.clear();
				computed = false;
				return true;
			}
		}
		return false;
	}

	/**
	 * Get the pixels which may be covered
	 */
	void getBounds(Rectangle bounds)
	{
		bounds.setBounds(minX, minY, maxX - minX, maxY - minY);
	}

	void addTo(Rectangle bounds)
	{
		final int x1 = Math.min(bounds.x, minX), x2 = Math.max(bounds.x + bounds.width, maxX);
		final int y1 = Math.min(bounds.y, minY), y2 = Math.max(bounds.y + bounds.height, maxY);
		bounds.setBounds(x1, y1, x2 - x1, y2 - y1);
	}

	boolean isInside(int x1, int y1, int x2, int y2)
	{
		return minX >= x1 && minY >= y1 && maxX <= x2 && maxY <= y2;
	}

	private void addLine(double x1, double y1, double x2, double y2)
	{
		if (y1 == y2)
		{
			return;
		}

		if (linesLength == lines.length)
		{
			lines = Arrays.copyOf(lines, linesLength * 2);
		}
		lines[linesLength++] = x1;
		lines[linesLength++] = y1;
		lines[linesLength++] = x2;
		lines[linesLength++] = y2;
	}

	private void createEdges()
	{
		if (edgeX.length < linesLength / 4)
		{
			final int length = lines.length / 4;
			edgeX = new long[length];
			edgeStep = new long[length];
			edgeFrom = new int[length];
			edgeTo = new int[length];
			edgeWinding = new int[length];
		}

		final int firstRow = minY << ROW_BITS;
		final long left = (long) minX << SAMPLE_BITS + FRACTION_BITS;
		int edge = 0;
		for (int i = 0; i < linesLength; i += 4)
		{
			double x1 = lines[i] * SAMPLES;
			double y1 = lines[i + 1] * ROWS - .5;
			double x2 = lines[i + 2] * SAMPLES;
			double y2 = lines[i + 3] * ROWS - .5;
			int winding = 1;
			if (y1 > y2)
			{
				double t = x1;
				x1 = x2;
				x2 = t;
				t = y1;
				y1 = y2;
				y2 = t;
				winding = -1;
			}

			final int from = ceil(y1);
			final int to = ceil(y2);
			if (from >= to)
			{
				continue;
			}

			final double slope = (x1 - x2) / (y1 - y2);
			// Rounded to the nearest sample, and then to 31 bits of fraction, the same way as Java does
			edgeX[edge] = ((long) (0x1p32 * (x1 + (from - y1) * slope)) + 0x7fffffffL >> 1) - left;
			edgeStep[edge] = (long) (0x1p32 * slope) >> 1;
			edgeFrom[edge] = from - firstRow;
			edgeTo[edge] = to - firstRow;
			edgeWinding[edge] = winding;
			++edge;
		}
		edgeCount = edge;
	}

	private static int ceil(double d)
	{
		final int i = (int) d;
		return i < d ? i + 1 : i;
	}

	/**
	 * @return false if there are more edges in a row than the capacity
	 */
	private boolean sortEdges()
	{
		final int height = maxY - minY;
		if (counts.length < height)
		{
			counts = new int[height];
			mixed = new boolean[height];
		}
		if (rowEdges.length < height * capacity)
		{
			rowEdges = new int[height * capacity];
			rowX = new long[height * capacity];
		}
		Arrays.fill(counts, 0, height, 0);
		Arrays.fill(mixed, 0, height, false);

		for (int edge = 0; edge < edgeCount; ++edge)
		{
			final int from = edgeFrom[edge];
			final int to = edgeTo[edge];
			final int first = from >> ROW_BITS;
			final int last = to - 1 >> ROW_BITS;
			if ((from & ROWS - 1) != 0)
			{
				mixed[first] = true;
			}
			if ((to & ROWS - 1) != 0)
			{
				mixed[last] = true;
			}

			final long step = edgeStep[edge] << ROW_BITS;
			long x = edgeX[edge] - (from & ROWS - 1) * edgeStep[edge];
			for (int y = first; y <= last; ++y, x += step)
			{
				final int count = counts[y];
				if (count == capacity)
				{
					return false;
				}
				counts[y] = count + 1;

				final int start = y * capacity;
				int i = start + count;
				for (; i > start && rowX[i - 1] > x; --i)
				{
					rowX[i] = rowX[i - 1];
					rowEdges[i] = rowEdges[i - 1];
				}
				rowX[i] = x;
				rowEdges[i] = edge;
			}
		}
		return true;
	}

	/**
	 * @return the coverage of the shape which was loaded last
	 */
	PixelCoverage getCoverage()
	{
		if (!computed)
		{
			computed = true;
			final int width = startRows();
			for (int y = 0; y < maxY - minY; ++y)
			{
				addRow(y);
				addRuns(y + minY, width);
			}
		}
		return coverage;
	}

	/**
	 * Blend a color into the pixels of an image, which has to contain all of the shape. This gives the same result as
	 * blending {@link #getCoverage()}, without storing it first.
	 *
	 * @param origin index of the pixel at 0, 0
	 * @param colors the premultiplied color for each coverage from 0 to 255
	 */
	void blend(int[] pixels, int origin, int stride, int mask, int[] colors)
	{
		final int width = startRows();
		for (int y = 0; y < maxY - minY; ++y)
		{
			if (counts[y] != 0)
			{
				addRow(y);
				blendRow(pixels, origin + (y + minY) * stride + minX, width, mask, colors);
			}
		}
	}

	/**
	 * @return the width of the rows
	 */
	private int startRows()
	{
		final int width = maxX - minX + 2;
		if (deltas.length < width)
		{
			deltas = new int[width];
			touched = new long[(width >> 6) + 1];
		}
		return width;
	}

	/**
	 * Compute the changes of the coverage in a row of pixels
	 */
	private void addRow(int y)
	{
		if (mixed[y])
		{
			addMixedRows(y);
			return;
		}

		final int start = y * capacity;
		final int count = counts[y];
		for (int i = 0; i < count; ++i)
		{
			activeX[i] = rowX[start + i];
			activeEdges[i] = rowEdges[start + i];
		}
		addRows(count, ROWS);
	}

	private void blendRow(int[] pixels, int row, int width, int mask, int[] colors)
	{
		int covered = 0;
		int x = 0;
		for (int i = 0; i <= width >> 6; ++i)
		{
			long bits = touched[i];
			touched[i] = 0;
			while (bits != 0)
			{
				// the coverage is the same up to the next pixel which was changed
				final int next = (i << 6) + Long.numberOfTrailingZeros(bits);
				if (covered != 0 && x != next)
				{
					PixelRasterizer.blendRun(pixels, row + x, row + next, colors[toAlpha(covered)], mask);
				}

				x = next;
				bits >>>= next;
				do
				{
					covered += deltas[x];
					deltas[x] = 0;
					PixelRasterizer.blendPixel(pixels, row + x, colors[toAlpha(covered)], mask);
					++x;
					bits >>>= 1;
				}
				while ((bits & 1) != 0);
				bits <<= x;
			}
		}
	}

	/**
	 * Java rounds the coverage up from three quarters
	 */
	private static int toAlpha(int covered)
	{
		return covered * 255 + FULL / 4 >> ROW_BITS + SAMPLE_BITS;
	}

	/**
	 * Add a row of pixels in parts, which each have the same edges in all of their rows of samples
	 */
	private void addMixedRows(int y)
	{
		final int firstRow = y << ROW_BITS;
		final int start = y * capacity;
		final int end = start + counts[y];

		int changes = 1 << ROWS; // rows where an edge starts, or no longer continues
		for (int i = start; i < end; ++i)
		{
			final int edge = rowEdges[i];
			changes |= 1 << Math.max(edgeFrom[edge] - firstRow, 0) | 1 << Math.min(edgeTo[edge] - firstRow, ROWS);
		}

		for (int row = Integer.numberOfTrailingZeros(changes); row < ROWS; )
		{
			changes &= changes - 1;
			final int nextRow = Integer.numberOfTrailingZeros(changes);

			int count = 0;
			for (int i = start; i < end; ++i)
			{
				final int edge = rowEdges[i];
				if (edgeFrom[edge] <= firstRow + row && edgeTo[edge] > firstRow + row)
				{
					activeEdges[count] = edge;
					activeX[count++] = rowX[i] + row * edgeStep[edge];
				}
			}
			sortActive(count);
			addRows(count, nextRow - row);
			row = nextRow;
		}
	}

	private void sortActive(int count)
	{
		for (int i = 1; i < count; ++i)
		{
			final long x = activeX[i];
			final int edge = activeEdges[i];
			int j = i;
			for (; j > 0 && activeX[j - 1] > x; --j)
			{
				activeX[j] = activeX[j - 1];
				activeEdges[j] = activeEdges[j - 1];
			}
			activeX[j] = x;
			activeEdges[j] = edge;
		}
	}

	/**
	 * Add rows of samples which are crossed by all of the active edges
	 */
	private void addRows(int count, int rows)
	{
		if (rows > 1 && !isSorted(count, rows - 1))
		{
			for (int row = 0; row < rows; ++row)
			{
				sortActive(count);
				addRows(count, 1);
				for (int i = 0; i < count; ++i)
				{
					activeX[i] += edgeStep[activeEdges[i]];
				}
			}
			return;
		}

		int winding = 0;
		for (int i = 0; i < count; ++i)
		{
			final int edge = activeEdges[i];
			final int next = evenOdd ? winding ^ 1 : winding + edgeWinding[edge];
			if (winding == 0 || next == 0)
			{
				addEdge(activeX[i], edgeStep[edge], rows, winding == 0 ? 1 : -1);
			}
			winding = next;
		}
	}

	/**
	 * Check whether the active edges are still in the same order at a later row. As they are straight, they don't
	 * cross each other in between either.
	 */
	private boolean isSorted(int count, int row)
	{
		long previous = Long.MIN_VALUE;
		for (int i = 0; i < count; ++i)
		{
			final long x = activeX[i] + row * edgeStep[activeEdges[i]];
			if (x < previous)
			{
				return false;
			}
			previous = x;
		}
		return true;
	}

	/**
	 * Change the coverage right of an edge
	 */
	private void addEdge(long x, long step, int rows, int sign)
	{
		final int pixel = (int) (x >> FRACTION_BITS + SAMPLE_BITS);
		final int lastPixel = (int) (x + (rows - 1) * step >> FRACTION_BITS + SAMPLE_BITS);
		if (pixel == lastPixel)
		{
			int outside = 0;
			for (int i = 0; i < rows; ++i, x += step)
			{
				outside += (int) (x >> FRACTION_BITS) & SAMPLES - 1;
			}
			deltas[pixel] += sign * (rows * SAMPLES - outside);
			deltas[pixel + 1] += sign * outside;
			touch(pixel, pixel + 1);
			return;
		}

		for (int i = 0; i < rows; ++i, x += step)
		{
			final int sample = (int) (x >> FRACTION_BITS);
			final int outside = sample & SAMPLES - 1;
			deltas[sample >> SAMPLE_BITS] += sign * (SAMPLES - outside);
			deltas[(sample >> SAMPLE_BITS) + 1] += sign * outside;
		}
		touch(Math.min(pixel, lastPixel), Math.max(pixel, lastPixel) + 1);
	}

	private void touch(int from, int to)
	{
		final int first = from >> 6;
		final int last = to >> 6;
		if (first == last)
		{
			touched[first] |= -1L << from & -1L >>> ~to;
			return;
		}

		touched[first] |= -1L << from;
		for (int i = first + 1; i < last; ++i)
		{
			touched[i] = -1;
		}
		touched[last] |= -1L >>> ~to;
	}

	private void addRuns(int y, int width)
	{
		int covered = 0;
		int from = 0;
		for (int i = 0; i <= width >> 6; ++i)
		{
			for (long bits = touched[i]; bits != 0; bits &= bits - 1)
			{
				final int x = (i << 6) + Long.numberOfTrailingZeros(bits);
				final int delta = deltas[x];
				if (delta == 0)
				{
					continue;
				}

				deltas[x] = 0;
				final int alpha = toAlpha(covered);
				if (alpha != 0)
				{
					coverage.add(minX + from, minX + x, y, alpha);
				}
				covered += delta;
				from = x;
			}
			touched[i] = 0;
		}
	}
}
