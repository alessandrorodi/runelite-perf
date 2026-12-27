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
package net.runelite.client.ui.overlay.outline;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * The pixels which are covered by a model, and finds those around them, 32 at a time.
 */
class OutlineMask
{
	/**
	 * How far the pixels in a group are from the model, and how much of the alpha of the outline they get
	 */
	static class Group
	{
		final int dx;
		final int dy;
		final double alphaMultiply;

		Group(int dx, int dy, double alphaMultiply)
		{
			this.dx = dx;
			this.dy = dy;
			this.alphaMultiply = alphaMultiply;
		}
	}

	/**
	 * Parts of the bitset, which can contain the same pixel more than once
	 */
	private static class PixelList
	{
		private int[] entries = new int[256]; // position in the bitset, and pixels
		private int length;

		private void add(int position, int pixels)
		{
			if (pixels == 0)
			{
				return;
			}
			if (length > 0 && entries[length - 2] == position)
			{
				entries[length - 1] |= pixels;
				return;
			}

			if (length == entries.length)
			{
				entries = Arrays.copyOf(entries, length * 2);
			}
			entries[length] = position;
			entries[length + 1] = pixels;
			length += 2;
		}
	}

	private static final int MAX_UNUSED_LISTS = 32;
	private static final int MAX_UNUSED_LIST_SIZE = 4096;

	private int x, y; // of the first pixel, in the image
	private int height;
	private int stride; // ints per row
	private int length;
	private int lastMask; // pixels in the last int of a row which are not clipped

	private int[] pixels = new int[0]; // a bit for each pixel
	private int[] outline = new int[0];
	private int[] row = new int[0];
	private PixelList[] groups = new PixelList[0]; // pixels of each group which were not drawn yet
	private final Deque<PixelList> unusedLists = new ArrayDeque<>();

	/**
	 * Clear the mask, and move it to a part of the image
	 */
	void reset(int x1, int y1, int x2, int y2)
	{
		x = x1;
		y = y1;
		height = y2 - y1;
		stride = x2 - x1 + 31 >> 5;
		length = stride * height;
		lastMask = -1 >>> (x1 - x2 & 31);
		if (pixels.length < length)
		{
			pixels = new int[length + length / 4];
		}
		else
		{
			Arrays.fill(pixels, 0, length, 0);
		}
		if (row.length < stride)
		{
			row = new int[stride];
		}
	}

	/**
	 * Add the pixels of a row from x1 to x2, exclusive, which have to be inside of the mask
	 */
	void add(int x1, int x2, int y)
	{
		if (x1 >= x2)
		{
			return;
		}

		final int from = x1 - x;
		final int to = x2 - 1 - x;
		final int offset = (y - this.y) * stride;
		final int first = offset + (from >> 5);
		final int last = offset + (to >> 5);
		if (first == last)
		{
			pixels[first] |= -1 << from & -1 >>> ~to;
			return;
		}

		pixels[first] |= -1 << from;
		for (int i = first + 1; i < last; ++i)
		{
			pixels[i] = -1;
		}
		pixels[last] |= -1 >>> ~to;
	}

	/**
	 * Set the color of all pixels which are at most {@code outlineWidth} away from the ones in the mask
	 */
	void draw(int[] image, int imageWidth, int outlineWidth, int color)
	{
		if (outline.length < length)
		{
			outline = new int[pixels.length];
		}
		else
		{
			Arrays.fill(outline, 0, length, 0);
		}
		for (int y = 0; y < height; ++y)
		{
			final int offset = y * stride;
			int any = 0;
			for (int i = 0; i < stride; ++i)
			{
				any |= row[i] = pixels[offset + i];
			}
			if (any == 0)
			{
				continue;
			}

			// Pixels further away in y reach less far in x, so start with those and widen the row in between
			int reach = 0;
			for (int dy = outlineWidth; dy >= 0; --dy)
			{
				while ((reach + 1) * (reach + 1) + dy * dy <= outlineWidth * outlineWidth)
				{
					widenRow();
					++reach;
				}
				if (y >= dy)
				{
					addRow(offset - dy * stride);
				}
				if (y + dy < height)
				{
					addRow(offset + dy * stride);
				}
			}
		}

		for (int y = 0; y < height; ++y)
		{
			for (int i = 0; i < stride; ++i)
			{
				final int position = y * stride + i;
				int bits = outline[position] & ~pixels[position];
				if (i == stride - 1)
				{
					bits &= lastMask;
				}

				final int first = (this.y + y) * imageWidth + x + (i << 5);
				for (; bits != 0; bits &= bits - 1)
				{
					image[first + Integer.numberOfTrailingZeros(bits)] = color;
				}
			}
		}
	}

	private void widenRow()
	{
		int previous = 0;
		int current = row[0];
		for (int i = 0; i < stride; ++i)
		{
			final int next = i + 1 < stride ? row[i + 1] : 0;
			row[i] = current | current << 1 | current >>> 1 | previous >>> 31 | next << 31;
			previous = current;
			current = next;
		}
	}

	private void addRow(int offset)
	{
		for (int i = 0; i < stride; ++i)
		{
			outline[offset + i] |= row[i];
		}
	}

	/**
	 * Blend a color into the pixels around the ones in the mask, with an alpha that depends on their distance.
	 *
	 * <p>Each group consists of the neighbors of pixels in groups which are closer. Pixels are drawn as part of the
	 * first group they are in, and are added to the mask.
	 *
	 * @param order the groups, by distance
	 */
	void blend(int[] image, int imageWidth, int outlineWidth, Color color, Group[] order)
	{
		final int groupStride = outlineWidth + 1;
		if (groups.length < groupStride * groupStride)
		{
			groups = new PixelList[groupStride * groupStride];
		}
		Arrays.fill(groups, null); // in case an earlier outline failed

		addNeighbors(group(1, 0, outlineWidth), group(0, 1, outlineWidth));

		for (Group group : order)
		{
			final int alpha = (int) Math.round(color.getAlpha() * group.alphaMultiply);
			final int src = alpha << 24
				| color.getRed() * alpha / 255 << 16
				| color.getGreen() * alpha / 255 << 8
				| color.getBlue() * alpha / 255;
			final PixelList list = group(group.dx, group.dy, outlineWidth);
			drawGroup(
				image, imageWidth, src, 256 - alpha,
				list,
				group(group.dx + 1, group.dy, outlineWidth),
				group(group.dx, group.dy + 1, outlineWidth));
			groups[group.dy * groupStride + group.dx] = null;
			// a few large outlines shouldn't use memory forever
			if (list.entries.length <= MAX_UNUSED_LIST_SIZE && unusedLists.size() < MAX_UNUSED_LISTS)
			{
				unusedLists.push(list);
			}
		}
	}

	/**
	 * @return null if the group is too far away to be drawn
	 */
	private PixelList group(int dx, int dy, int outlineWidth)
	{
		if (dx * dx + dy * dy > outlineWidth * outlineWidth)
		{
			return null;
		}

		final int i = dy * (outlineWidth + 1) + dx;
		if (groups[i] == null)
		{
			groups[i] = unusedLists.isEmpty() ? new PixelList() : unusedLists.pop();
		}
		return groups[i];
	}

	private void addNeighbors(PixelList horizontal, PixelList vertical)
	{
		for (int y = 0; y < height; ++y)
		{
			for (int i = 0; i < stride; ++i)
			{
				final int position = y * stride + i;
				final int bits = pixels[position];
				final int left = i > 0 ? pixels[position - 1] : 0;
				final int right = i + 1 < stride ? pixels[position + 1] : 0;
				final int up = y > 0 ? pixels[position - stride] : 0;
				final int down = y + 1 < height ? pixels[position + stride] : 0;
				horizontal.add(position, (bits << 1 | bits >>> 1 | left >>> 31 | right << 31) & ~bits);
				vertical.add(position, (up | down) & ~bits);
			}
		}
	}

	private void drawGroup(int[] image, int imageWidth, int src, int inverseAlpha, PixelList group, PixelList horizontal, PixelList vertical)
	{
		for (int j = 0; j < group.length; j += 2)
		{
			final int position = group.entries[j];
			final int row = position / stride;
			final int column = position - row * stride;

			int bits = group.entries[j + 1] & ~pixels[position];
			if (column == stride - 1)
			{
				bits &= lastMask;
			}
			if (bits == 0)
			{
				continue;
			}

			pixels[position] |= bits;
			if (horizontal != null)
			{
				horizontal.add(position, (bits << 1 | bits >>> 1) & ~pixels[position]);
				if (column > 0)
				{
					horizontal.add(position - 1, bits << 31 & ~pixels[position - 1]);
				}
				if (column + 1 < stride)
				{
					horizontal.add(position + 1, bits >>> 31 & ~pixels[position + 1]);
				}
			}
			if (vertical != null)
			{
				if (row > 0)
				{
					vertical.add(position - stride, bits & ~pixels[position - stride]);
				}
				if (row + 1 < height)
				{
					vertical.add(position + stride, bits & ~pixels[position + stride]);
				}
			}

			final int first = (y + row) * imageWidth + x + (column << 5);
			for (; bits != 0; bits &= bits - 1)
			{
				final int pixel = first + Integer.numberOfTrailingZeros(bits);
				final int dst = image[pixel];
				image[pixel] = (src & 0xff00ff00) + ((dst & 0xff00ff00) * inverseAlpha >>> 8) & 0xff00ff00
					| (src & 0xff00ff) + ((dst & 0xff00ff) * inverseAlpha >>> 8) & 0xff00ff;
			}
		}
		group.length = 0;
	}
}
