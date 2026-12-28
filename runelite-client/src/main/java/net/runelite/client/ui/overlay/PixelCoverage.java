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
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.Arrays;
import javax.annotation.Nullable;

/**
 * The pixels which are at least partially covered by a shape
 */
final class PixelCoverage
{
	static final int RUN_SIZE = 4;
	static final int SOLID = -1;

	int[] runs; // x1, x2, y, and offset in partial or SOLID
	int runsLength;
	byte[] partial; // coverage from 1 to 254
	int partialLength;

	PixelCoverage()
	{
		runs = new int[256];
		partial = new byte[512];
	}

	/**
	 * @param runs used for the copy, or null to create an array of the right size
	 * @param partial like runs
	 */
	PixelCoverage(PixelCoverage other, @Nullable int[] runs, @Nullable byte[] partial)
	{
		this.runs = runs == null ? new int[other.runsLength] : runs;
		runsLength = other.runsLength;
		System.arraycopy(other.runs, 0, this.runs, 0, runsLength);
		this.partial = partial == null ? new byte[other.partialLength] : partial;
		partialLength = other.partialLength;
		System.arraycopy(other.partial, 0, this.partial, 0, partialLength);
	}

	/**
	 * Read the coverage from a shape drawn in white on a black grayscale image, and clear it
	 */
	static PixelCoverage take(BufferedImage image, Rectangle bounds)
	{
		final byte[] pixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
		final PixelCoverage coverage = new PixelCoverage();
		for (int y = bounds.y; y < bounds.y + bounds.height; ++y)
		{
			final int row = y * image.getWidth();
			final int end = bounds.x + bounds.width;
			int x = bounds.x;
			while (x < end)
			{
				final int start = x;
				final byte alpha = pixels[row + x++];
				while (x < end && pixels[row + x] == alpha)
				{
					++x;
				}
				if (alpha != 0)
				{
					coverage.add(start, x, y, alpha & 0xff);
				}
			}
			Arrays.fill(pixels, row + bounds.x, row + end, (byte) 0);
		}
		return new PixelCoverage(coverage, null, null);
	}

	void clear()
	{
		runsLength = 0;
		partialLength = 0;
	}

	/**
	 * Add pixels which are to the right of all others in the same row
	 *
	 * @param alpha from 1 to 255
	 */
	void add(int x1, int x2, int y, int alpha)
	{
		int offset = SOLID;
		if (alpha != 255)
		{
			offset = partialLength;
			partialLength += x2 - x1;
			if (partialLength > partial.length)
			{
				partial = Arrays.copyOf(partial, partialLength * 2);
			}
			for (int i = offset; i < partialLength; ++i)
			{
				partial[i] = (byte) alpha;
			}
		}

		final int previous = runsLength - RUN_SIZE;
		if (previous >= 0
			&& runs[previous + 1] == x1
			&& runs[previous + 2] == y
			&& runs[previous + 3] == SOLID == (alpha == 255))
		{
			runs[previous + 1] = x2;
			return;
		}

		if (runsLength == runs.length)
		{
			runs = Arrays.copyOf(runs, runsLength * 2);
		}
		runs[runsLength] = x1;
		runs[runsLength + 1] = x2;
		runs[runsLength + 2] = y;
		runs[runsLength + 3] = offset;
		runsLength += RUN_SIZE;
	}

	/**
	 * @return the size of the arrays in bytes
	 */
	int getSize()
	{
		return runs.length * Integer.BYTES + partial.length;
	}

	/**
	 * Whether the same pixels are covered by the same amount
	 */
	boolean matches(PixelCoverage other)
	{
		return Arrays.equals(runs, 0, runsLength, other.runs, 0, other.runsLength)
			&& Arrays.equals(partial, 0, partialLength, other.partial, 0, other.partialLength);
	}
}
