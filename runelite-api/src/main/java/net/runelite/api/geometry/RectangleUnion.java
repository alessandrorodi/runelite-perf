/*
 * Copyright (c) 2019 Abex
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
package net.runelite.api.geometry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

public class RectangleUnion
{
	// largest y range to look up rows in a table for, instead of searching for them
	private static final int MAX_ROW_TABLE = 4096;

	private RectangleUnion()
	{
	}

	@RequiredArgsConstructor
	@Getter
	@ToString
	public static class Rectangle
	{
		private final int x1, y1, x2, y2;
	}

	/**
	 * Returns a polygon representing the union of all of the passed rectangles.
	 */
	@Nullable
	public static Shapes<SimplePolygon> union(List<Rectangle> rectangles)
	{
		int count = rectangles.size();
		int[] x1 = new int[count];
		int[] y1 = new int[count];
		int[] x2 = new int[count];
		int[] y2 = new int[count];
		for (int i = 0; i < count; i++)
		{
			Rectangle r = rectangles.get(i);
			x1[i] = r.x1;
			y1[i] = r.y1;
			x2[i] = r.x2;
			y2[i] = r.y2;
		}
		return union(x1, y1, x2, y2, count);
	}

	/**
	 * Returns a polygon representing the union of the first {@code count} rectangles.
	 * Rectangles without any height are ignored. The passed arrays will be modified.
	 */
	@Nullable
	public static Shapes<SimplePolygon> union(int[] x1, int[] y1, int[] x2, int[] y2, int count)
	{
		// https://stackoverflow.com/a/35362615/2977136
		if (count == 0)
		{
			return null;
		}

		// Split the scan line into rows at every distinct y coordinate, so each rectangle covers whole rows
		int[] rowY = toRows(y1, y2, count);

		// Order the rectangles by their left edge, and again by their right edge. The order of rectangles
		// sharing an edge decides which vertices are emitted, so both sorts have to be stable.
		int[] scratch = new int[count];
		int[] lefts = new int[count];
		for (int i = 0; i < count; i++)
		{
			lefts[i] = i;
		}
		sort(x1, lefts, scratch);
		int[] rights = lefts.clone();
		sort(x2, rights, scratch);
		int[] rank = scratch;
		for (int i = 0; i < count; i++)
		{
			rank[rights[i]] = i;
		}

		// For each row of the scan line, the last position in rights of any rectangle which has covered it
		int[] coveredUntil = new int[rowY.length];
		Arrays.fill(coveredUntil, -1);
		Contours contours = new Contours(rowY);

		// Walk a beam left to right, colliding with any vertical edges of rectangles
		for (int l = 0, r = 0; r < count; )
		{
			int right = rights[r];
			if (right == -1)
			{
				r++;
				continue;
			}

			// get the next edge, preferring left edges
			int first = -1;
			if (l < count && x1[lefts[l]] <= x2[right])
			{
				int rect = lefts[l++];
				int until = rank[rect];
				int row = y1[rect];
				int end = y2[rect];
				while (row < end && coveredUntil[row] > until)
				{
					row++;
				}
				if (row >= end)
				{
					// Other rectangles cover all of this one until after it ends, so it has no visible edges
					rights[until] = -1;
					continue;
				}

				for (; row < end; row++)
				{
					int previous = coveredUntil[row];
					if (previous < until)
					{
						coveredUntil[row] = until;
					}
					if (previous < r)
					{
						// this row wasn't covered
						if (first == -1)
						{
							first = row;
						}
					}
					else if (first != -1)
					{
						contours.edge(x1[rect], first, row);
						first = -1;
					}
				}
				if (first != -1)
				{
					contours.edge(x1[rect], first, end);
				}
			}
			else
			{
				int end = y2[right];
				for (int row = y1[right]; row < end; row++)
				{
					if (coveredUntil[row] == r)
					{
						// this row is no longer covered
						if (first == -1)
						{
							first = row;
						}
					}
					else if (first != -1)
					{
						contours.edge(x2[right], first, row);
						first = -1;
					}
				}
				if (first != -1)
				{
					contours.edge(x2[right], first, end);
				}
				r++;
			}
		}

		return contours.out;
	}

	/**
	 * Replace y coordinates with their position in the returned array of sorted distinct coordinates
	 */
	private static int[] toRows(int[] y1, int[] y2, int count)
	{
		int min = Integer.MAX_VALUE;
		int max = Integer.MIN_VALUE;
		for (int i = 0; i < count; i++)
		{
			min = Math.min(min, Math.min(y1[i], y2[i]));
			max = Math.max(max, Math.max(y1[i], y2[i]));
		}

		if ((long) max - min >= MAX_ROW_TABLE)
		{
			int[] sorted = IntStream.concat(Arrays.stream(y1, 0, count), Arrays.stream(y2, 0, count))
				.sorted()
				.distinct()
				.toArray();
			for (int i = 0; i < count; i++)
			{
				y1[i] = Arrays.binarySearch(sorted, y1[i]);
				y2[i] = Arrays.binarySearch(sorted, y2[i]);
			}
			return sorted;
		}

		int[] rowOf = new int[max - min + 1];
		for (int i = 0; i < count; i++)
		{
			rowOf[y1[i] - min] = 1;
			rowOf[y2[i] - min] = 1;
		}
		int rows = 0;
		int[] rowY = new int[rowOf.length];
		for (int i = 0; i < rowOf.length; i++)
		{
			if (rowOf[i] != 0)
			{
				rowOf[i] = rows;
				rowY[rows++] = min + i;
			}
		}
		for (int i = 0; i < count; i++)
		{
			y1[i] = rowOf[y1[i] - min];
			y2[i] = rowOf[y2[i] - min];
		}
		return rowY;
	}

	/**
	 * Stable radix sort of the indices in {@code order} by their key
	 */
	private static void sort(int[] keys, int[] order, int[] scratch)
	{
		int min = Integer.MAX_VALUE;
		int max = Integer.MIN_VALUE;
		for (int i : order)
		{
			min = Math.min(min, keys[i]);
			max = Math.max(max, keys[i]);
		}

		// treated as unsigned, since it can overflow
		int range = max - min;
		int[] offsets = new int[257];
		for (int shift = 0; shift < Integer.SIZE && range >>> shift != 0; shift += 8)
		{
			Arrays.fill(offsets, 0);
			for (int i : order)
			{
				offsets[(keys[i] - min >>> shift & 0xff) + 1]++;
			}
			for (int i = 1; i < offsets.length; i++)
			{
				offsets[i] += offsets[i - 1];
			}
			for (int i : order)
			{
				scratch[offsets[keys[i] - min >>> shift & 0xff]++] = i;
			}
			System.arraycopy(scratch, 0, order, 0, order.length);
		}
	}

	/**
	 * Joins vertical edges into closed polygons
	 */
	private static class Contours
	{
		final Shapes<SimplePolygon> out = new Shapes<>(new ArrayList<>());

		final int[] rowY;
		// the unfinished polygon with an end at the top of each row, and which end that is
		final Chunk[] chunks;
		final boolean[] left;

		Contours(int[] rowY)
		{
			this.rowY = rowY;
			this.chunks = new Chunk[rowY.length];
			this.left = new boolean[rowY.length];
		}

		/**
		 * Add a vertical edge between the tops of two rows
		 */
		void edge(int x, int a, int b)
		{
			Chunk ca = chunks[a];
			Chunk cb = chunks[b];
			if (ca != null && cb != null)
			{
				push(x, a);
				push(x, b);
				chunks[a] = null;
				chunks[b] = null;

				if (ca == cb)
				{
					out.getShapes().add(ca);
				}
				else
				{
					join(a, ca, b, cb);
				}
			}
			else if (ca == null && cb == null)
			{
				Chunk c = new Chunk();
				attach(c, a, false);
				attach(c, b, true);
				push(x, a);
				push(x, b);
			}
			else if (ca == null)
			{
				push(x, b);
				chunks[b] = null;
				attach(cb, a, left[b]);
				push(x, a);
			}
			else
			{
				push(x, a);
				chunks[a] = null;
				attach(ca, b, left[a]);
				push(x, b);
			}
		}

		private void join(int a, Chunk ca, int b, Chunk cb)
		{
			Chunk leftChunk = left[b] ? ca : cb;
			Chunk rightChunk = left[b] ? cb : ca;
			if (left[a] == left[b])
			{
				(left[a] ? leftChunk : rightChunk).reverse();
			}
			rightChunk.appendTo(leftChunk);
			attach(leftChunk, leftChunk.leftRow, true);
			attach(leftChunk, rightChunk.rightRow, false);
		}

		private void attach(Chunk chunk, int row, boolean isLeft)
		{
			chunks[row] = chunk;
			left[row] = isLeft;
			if (isLeft)
			{
				chunk.leftRow = row;
			}
			else
			{
				chunk.rightRow = row;
			}
		}

		private void push(int x, int row)
		{
			if (left[row])
			{
				chunks[row].pushLeft(x, rowY[row]);
			}
			else
			{
				chunks[row].pushRight(x, rowY[row]);
			}
		}
	}

	private static class Chunk extends SimplePolygon
	{
		int leftRow, rightRow;

		@Override
		public void reverse()
		{
			super.reverse();
			int row = leftRow;
			leftRow = rightRow;
			rightRow = row;
		}
	}
}
