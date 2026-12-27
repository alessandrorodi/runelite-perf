/*
 * Copyright (c) 2026, alessandrorodi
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
package net.runelite.client.plugins.gpu;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.lwjgl.opengl.GL33C.*;

/** Ways to get an image of a frame from the GPU. */
abstract class Screenshots
{
	static final int LATER_FRAMES = 3;

	/** Request an image of the read framebuffer. */
	abstract void read(int width, int height);

	/** Called on each frame after the one that was read. */
	void update()
	{
	}

	/** Wait until all images are ready, and return them in the order in which they were requested. */
	abstract List<int[]> finish();

	/** The calls of GpuPlugin.screenshot in upstream, which wait for the GPU. */
	static class Upstream extends Screenshots
	{
		private final List<int[]> images = new ArrayList<>();

		@Override
		void read(int width, int height)
		{
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
			int[] pixels = pixels(image);
			glReadPixels(0, 0, width, height, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, pixels);
			int[] row = new int[width];
			for (int y0 = 0, y1 = height - 1; y0 < y1; ++y0, --y1)
			{
				System.arraycopy(pixels, y0 * width, row, 0, width);
				System.arraycopy(pixels, y1 * width, pixels, y0 * width, width);
				System.arraycopy(row, 0, pixels, y1 * width, width);
			}
			images.add(pixels);
		}

		@Override
		List<int[]> finish()
		{
			List<int[]> result = new ArrayList<>(images);
			images.clear();
			return result;
		}
	}

	/** The plugin's ScreenshotReader, built from the working tree. */
	static class Plugin extends Screenshots
	{
		private final ExecutorService executor = Executors.newSingleThreadExecutor(r ->
		{
			Thread thread = new Thread(r);
			thread.setDaemon(true);
			return thread;
		});
		private final ScreenshotReader reader = new ScreenshotReader();
		private final List<int[]> images = Collections.synchronizedList(new ArrayList<>());

		@Override
		void read(int width, int height)
		{
			reader.read(width, height, executor, image -> images.add(pixels(image)));
		}

		@Override
		void update()
		{
			reader.update();
		}

		@Override
		List<int[]> finish()
		{
			reader.destroy();
			List<int[]> result = new ArrayList<>(images);
			images.clear();
			return result;
		}
	}

	private static int[] pixels(Image image)
	{
		return ((DataBufferInt) ((BufferedImage) image).getRaster().getDataBuffer()).getData();
	}

	/** Clears the framebuffer to a color, except for a corner in another one. */
	static void draw(int width, int height, int frame)
	{
		glClearColor((frame * 37 % 256) / 255f, (frame * 91 % 256) / 255f, (frame * 53 % 256) / 255f, 1);
		glClear(GL_COLOR_BUFFER_BIT);
		glEnable(GL_SCISSOR_TEST);
		glScissor(0, 0, Math.max(1, width / 3), Math.max(1, height / 4));
		glClearColor(1, (frame * 17 % 256) / 255f, 0, 1);
		glClear(GL_COLOR_BUFFER_BIT);
		glDisable(GL_SCISSOR_TEST);
	}

	/**
	 * Reads some of many frames, a few of them in a row, and stops while images are still being read.
	 * Each image must show the frame that it was requested for, like upstream's.
	 */
	static boolean matchUpstream(int width, int height)
	{
		Upstream upstream = new Upstream();
		Plugin plugin = new Plugin();
		boolean same = true;
		for (int start = 0; start < 3; ++start)
		{
			for (int frame = 0; frame < 20 + start; ++frame)
			{
				draw(width, height, frame);
				plugin.update();
				if (frame % 7 < 3)
				{
					// odd sizes too
					plugin.read(width - frame % 3, height - frame % 2);
					upstream.read(width - frame % 3, height - frame % 2);
				}
			}
			List<int[]> expected = upstream.finish();
			List<int[]> actual = plugin.finish();
			same &= expected.size() == actual.size();
			for (int i = 0; same && i < expected.size(); ++i)
			{
				same = Arrays.equals(expected.get(i), actual.get(i));
			}
		}
		return same;
	}
}
