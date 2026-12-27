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
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import static org.lwjgl.opengl.GL33C.*;

/**
 * Reads images of the framebuffer without waiting for the gpu.
 *
 * The gpu copies the frame to a buffer after it has drawn it, and the frames after that check whether the copy is
 * done. The image is then created from the buffer on another thread.
 */
@Slf4j
class ScreenshotReader
{
	@RequiredArgsConstructor
	private static class Readback
	{
		private final int width;
		private final int height;
		private final Executor executor;
		private final Consumer<Image> consumer;
		private int pbo;
		private long fence;
		// set once the buffer is mapped
		private FutureTask<?> task;
	}

	private final Deque<Readback> pending = new ArrayDeque<>();

	/**
	 * Read the current read buffer. The consumer is called by the executor, or by {@link #destroy()} if the image is
	 * not ready before.
	 */
	void read(int width, int height, Executor executor, Consumer<Image> consumer)
	{
		Readback readback = new Readback(width, height, executor, consumer);
		readback.pbo = glGenBuffers();
		glBindBuffer(GL_PIXEL_PACK_BUFFER, readback.pbo);
		glBufferData(GL_PIXEL_PACK_BUFFER, (long) width * height * Integer.BYTES, GL_STREAM_READ);
		glReadPixels(0, 0, width, height, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, 0);
		glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
		readback.fence = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
		pending.add(readback);
	}

	/**
	 * Continue with the images which are ready. This is called on each frame.
	 */
	void update()
	{
		if (!pending.isEmpty())
		{
			pending.removeIf(this::advance);
		}
	}

	/**
	 * Finish all images which were requested, and free the buffers
	 */
	void destroy()
	{
		if (pending.isEmpty())
		{
			return;
		}

		glFinish();
		update();
		for (Readback readback : pending)
		{
			if (readback.task != null)
			{
				// runs it here if it is still waiting for the executor
				readback.task.run();
				try
				{
					readback.task.get();
				}
				catch (Exception ex)
				{
					log.warn("error creating screenshot", ex);
				}
			}
			free(readback);
		}
		pending.clear();
	}

	private boolean advance(Readback readback)
	{
		if (readback.task != null)
		{
			if (!readback.task.isDone())
			{
				return false;
			}

			free(readback);
			return true;
		}

		if (glClientWaitSync(readback.fence, 0, 0) == GL_TIMEOUT_EXPIRED)
		{
			return false;
		}

		final long size = (long) readback.width * readback.height * Integer.BYTES;
		glBindBuffer(GL_PIXEL_PACK_BUFFER, readback.pbo);
		ByteBuffer buffer = glMapBufferRange(GL_PIXEL_PACK_BUFFER, 0, size, GL_MAP_READ_BIT);
		glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
		if (buffer == null)
		{
			log.warn("unable to map screenshot buffer (size: {} err: {})", size, glGetError());
			free(readback);
			return true;
		}

		final IntBuffer pixels = buffer.asIntBuffer();
		readback.task = new FutureTask<>(() ->
		{
			try
			{
				readback.consumer.accept(toImage(pixels, readback.width, readback.height));
			}
			catch (Throwable ex) // also when there is not enough memory
			{
				log.error("error creating screenshot", ex);
			}
		}, null);
		readback.executor.execute(readback.task);
		return false;
	}

	private static void free(Readback readback)
	{
		glDeleteSync(readback.fence);
		glDeleteBuffers(readback.pbo); // this also unmaps it
	}

	private static BufferedImage toImage(IntBuffer source, int width, int height)
	{
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();

		// glReadPixels returns rows bottom-up, flip them to top-down
		for (int y = height - 1; y >= 0; --y)
		{
			source.get(pixels, y * width, width);
		}

		return image;
	}
}
