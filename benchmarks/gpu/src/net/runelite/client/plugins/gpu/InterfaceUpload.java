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

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL44C.*;

/** Ways to get the interface, an int[] the client draws into, onto the GPU each frame. */
abstract class InterfaceUpload
{
	final int width, height, texture;

	InterfaceUpload(int width, int height)
	{
		this.width = width;
		this.height = height;
		texture = glGenTextures();
		glBindTexture(GL_TEXTURE_2D, texture);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
		glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_BGRA, GL_UNSIGNED_BYTE, 0L);
		glBindTexture(GL_TEXTURE_2D, 0);
	}

	abstract void upload(int[] pixels);

	void free()
	{
		glDeleteTextures(texture);
	}

	void toTexture(int pbo, long offset)
	{
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
		glBindTexture(GL_TEXTURE_2D, texture);
		glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, offset);
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
		glBindTexture(GL_TEXTURE_2D, 0);
	}

	/** The calls of GpuPlugin.prepareInterfaceTexture: a fresh buffer every frame, one thread. */
	static class Upstream extends InterfaceUpload
	{
		private final int pbo = glGenBuffers();

		Upstream(int width, int height)
		{
			super(width, height);
		}

		@Override
		void upload(int[] pixels)
		{
			glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
			glBufferData(GL_PIXEL_UNPACK_BUFFER, (long) width * height * Integer.BYTES, GL_STREAM_DRAW);
			ByteBuffer buf = glMapBuffer(GL_PIXEL_UNPACK_BUFFER, GL_WRITE_ONLY);
			buf.asIntBuffer().put(pixels, 0, width * height);
			glUnmapBuffer(GL_PIXEL_UNPACK_BUFFER);
			toTexture(pbo, 0);
		}

		@Override
		void free()
		{
			super.free();
			glDeleteBuffers(pbo);
		}
	}

	/** Candidate: a buffer that stays mapped, used in thirds, copied into by one or more threads. */
	static class Persistent extends InterfaceUpload
	{
		private static final int PARTS = 3;

		private final int pbo = glGenBuffers();
		private final long[] fences = new long[PARTS];
		private final ExecutorService pool;
		private final int threads;
		private final IntBuffer[][] slices;
		private int part;

		Persistent(int width, int height, int threads)
		{
			super(width, height);
			this.threads = threads;
			int n = width * height;
			int flags = GL_MAP_WRITE_BIT | GL_MAP_PERSISTENT_BIT | GL_MAP_COHERENT_BIT;
			glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
			glBufferStorage(GL_PIXEL_UNPACK_BUFFER, (long) n * Integer.BYTES * PARTS, flags);
			IntBuffer all = glMapBufferRange(GL_PIXEL_UNPACK_BUFFER, 0, (long) n * Integer.BYTES * PARTS, flags).asIntBuffer();
			glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
			slices = new IntBuffer[PARTS][threads];
			for (int p = 0; p < PARTS; ++p)
			{
				for (int t = 0; t < threads; ++t)
				{
					IntBuffer slice = all.duplicate();
					slice.position(n * p + start(t));
					slices[p][t] = slice.slice();
				}
			}
			pool = threads == 1 ? null : Executors.newFixedThreadPool(threads - 1, r ->
			{
				Thread t = new Thread(r, "interface-copy");
				t.setDaemon(true);
				return t;
			});
		}

		private int start(int thread)
		{
			return height * thread / threads * width;
		}

		private void copy(int[] pixels, int thread)
		{
			IntBuffer to = slices[part][thread];
			to.clear();
			to.put(pixels, start(thread), start(thread + 1) - start(thread));
		}

		@Override
		void upload(int[] pixels)
		{
			if (fences[part] != 0)
			{
				glClientWaitSync(fences[part], GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L);
				glDeleteSync(fences[part]);
			}

			Future<?>[] others = new Future<?>[threads];
			for (int t = 1; t < threads; ++t)
			{
				int thread = t;
				others[t] = pool.submit(() -> copy(pixels, thread));
			}
			copy(pixels, 0);
			for (int t = 1; t < threads; ++t)
			{
				try
				{
					others[t].get();
				}
				catch (Exception e)
				{
					throw new IllegalStateException(e);
				}
			}

			toTexture(pbo, (long) width * height * Integer.BYTES * part);
			fences[part] = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
			part = (part + 1) % PARTS;
		}

		@Override
		void free()
		{
			super.free();
			if (pool != null)
			{
				pool.shutdown();
			}
			for (long fence : fences)
			{
				glDeleteSync(fence);
			}
			glDeleteBuffers(pbo);
		}
	}

	/** Reads the texture back, for the check that every way uploads the same pixels. */
	int[] read()
	{
		IntBuffer buf = BufferUtils.createIntBuffer(width * height);
		glBindTexture(GL_TEXTURE_2D, texture);
		glGetTexImage(GL_TEXTURE_2D, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, buf);
		glBindTexture(GL_TEXTURE_2D, 0);
		int[] out = new int[width * height];
		buf.get(out);
		return out;
	}
}
