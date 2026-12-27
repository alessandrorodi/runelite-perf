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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import static org.junit.Assert.assertArrayEquals;
import org.junit.Test;

/**
 * Compares {@link OutlineMask} to finding the pixels of an outline one at a time
 */
public class OutlineMaskTest
{
	private static final int WIDTH = 150;
	private static final int HEIGHT = 90;
	private static final int ITERATIONS = 2000;

	private final Random random = new Random(42);
	private final OutlineMask mask = new OutlineMask();
	private final boolean[][] covered = new boolean[HEIGHT][WIDTH];

	private int x1, y1, x2, y2;

	@Test
	public void testDraw()
	{
		for (int i = 0; i < ITERATIONS; ++i)
		{
			fillRandom();
			final int outlineWidth = 1 + random.nextInt(10);
			final int[] expected = randomImage();
			final int[] actual = expected.clone();

			for (int y = y1; y < y2; ++y)
			{
				for (int x = x1; x < x2; ++x)
				{
					if (!covered[y][x] && isNearCovered(x, y, outlineWidth))
					{
						expected[y * WIDTH + x] = 0xff123456;
					}
				}
			}

			mask.draw(actual, WIDTH, outlineWidth, 0xff123456);
			assertArrayEquals("iteration " + i, expected, actual);
		}
	}

	private boolean isNearCovered(int x, int y, int distance)
	{
		for (int cy = Math.max(y - distance, y1); cy <= Math.min(y + distance, y2 - 1); ++cy)
		{
			for (int cx = Math.max(x - distance, x1); cx <= Math.min(x + distance, x2 - 1); ++cx)
			{
				if (covered[cy][cx] && (cx - x) * (cx - x) + (cy - y) * (cy - y) <= distance * distance)
				{
					return true;
				}
			}
		}
		return false;
	}

	@Test
	public void testBlend()
	{
		for (int i = 0; i < ITERATIONS; ++i)
		{
			fillRandom();
			final int outlineWidth = 1 + random.nextInt(random.nextInt(10) == 0 ? 30 : 8);
			final Color color = new Color(random.nextInt(), true);
			final OutlineMask.Group[] groups = randomGroups(outlineWidth);
			final int[] expected = randomImage();
			final int[] actual = expected.clone();

			blendPixels(expected, outlineWidth, color, groups);
			mask.blend(actual, WIDTH, outlineWidth, color, groups);
			assertArrayEquals("iteration " + i, colors(expected), colors(actual));
		}
	}

	private static int[] colors(int[] image)
	{
		return Arrays.stream(image).map(pixel -> pixel & 0xffffff).toArray();
	}

	/**
	 * Pixels wait in the queue of their group until all of the closer groups are drawn
	 */
	private void blendPixels(int[] image, int outlineWidth, Color color, OutlineMask.Group[] groups)
	{
		final int size = outlineWidth + 2;
		final List<List<int[]>> queues = new ArrayList<>();
		for (int i = 0; i < size * size; ++i)
		{
			queues.add(new ArrayList<>());
		}

		for (int y = y1; y < y2; ++y)
		{
			for (int x = x1; x < x2; ++x)
			{
				if (covered[y][x])
				{
					addNeighbors(queues.get(1), queues.get(size), x, y);
				}
			}
		}

		for (OutlineMask.Group group : groups)
		{
			final int alpha = (int) Math.round(color.getAlpha() * group.alphaMultiply);
			for (int[] pixel : queues.get(group.dy * size + group.dx))
			{
				final int x = pixel[0];
				final int y = pixel[1];
				if (covered[y][x])
				{
					continue;
				}
				covered[y][x] = true;

				// The client's image is opaque, so the highest bits of the alpha don't matter
				final int dst = image[y * WIDTH + x];
				image[y * WIDTH + x] = blend(color.getRed() * alpha / 255, dst, 16, alpha)
					| blend(color.getGreen() * alpha / 255, dst, 8, alpha)
					| blend(color.getBlue() * alpha / 255, dst, 0, alpha);

				addNeighbors(queues.get(group.dy * size + group.dx + 1), queues.get((group.dy + 1) * size + group.dx), x, y);
			}
		}
	}

	private static int blend(int src, int dst, int shift, int alpha)
	{
		return (src + ((dst >>> shift & 0xff) * (256 - alpha) >> 8) & 0xff) << shift;
	}

	private void addNeighbors(List<int[]> horizontal, List<int[]> vertical, int x, int y)
	{
		if (x > x1)
		{
			horizontal.add(new int[]{x - 1, y});
		}
		if (x + 1 < x2)
		{
			horizontal.add(new int[]{x + 1, y});
		}
		if (y > y1)
		{
			vertical.add(new int[]{x, y - 1});
		}
		if (y + 1 < y2)
		{
			vertical.add(new int[]{x, y + 1});
		}
	}

	private OutlineMask.Group[] randomGroups(int outlineWidth)
	{
		final List<OutlineMask.Group> groups = new ArrayList<>();
		for (int dx = 0; dx <= outlineWidth; ++dx)
		{
			for (int dy = 0; dy <= outlineWidth; ++dy)
			{
				if (dx + dy > 0 && dx * dx + dy * dy <= outlineWidth * outlineWidth)
				{
					groups.add(new OutlineMask.Group(dx, dy, random.nextDouble()));
				}
			}
		}
		groups.sort((a, b) -> Integer.compare(a.dx * a.dx + a.dy * a.dy, b.dx * b.dx + b.dy * b.dy));
		return groups.toArray(new OutlineMask.Group[0]);
	}

	/**
	 * Cover a random part of the image with rows, like the triangles of a model do
	 */
	private void fillRandom()
	{
		x1 = random.nextInt(60);
		y1 = random.nextInt(40);
		x2 = x1 + 1 + random.nextInt(WIDTH - x1);
		y2 = y1 + 1 + random.nextInt(HEIGHT - y1);
		mask.reset(x1, y1, x2, y2);
		for (boolean[] row : covered)
		{
			Arrays.fill(row, false);
		}

		for (int i = random.nextInt(12); i > 0; --i)
		{
			final int left = x1 + random.nextInt(x2 - x1);
			final int right = left + random.nextInt(x2 - left + 1);
			final int top = y1 + random.nextInt(y2 - y1);
			final int bottom = top + 1 + random.nextInt(Math.min(20, y2 - top));
			for (int y = top; y < bottom; ++y)
			{
				mask.add(left, right, y);
				if (left < right)
				{
					Arrays.fill(covered[y], left, right, true);
				}
			}
		}
	}

	private int[] randomImage()
	{
		return random.ints(WIDTH * HEIGHT).toArray();
	}
}
