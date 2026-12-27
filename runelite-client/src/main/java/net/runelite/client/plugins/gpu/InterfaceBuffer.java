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
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.opengl.GL44C.GL_MAP_COHERENT_BIT;
import static org.lwjgl.opengl.GL44C.GL_MAP_PERSISTENT_BIT;
import static org.lwjgl.opengl.GL44C.glBufferStorage;

/**
 * Transfers the interface pixels to a texture.
 *
 * Allocating and mapping a new buffer for each frame is expensive, so if the driver supports it this uses
 * one buffer which always stays mapped. It has room for {@link #PARTS} frames, which are used in turn. Each
 * part is guarded by a fence, so that it is not written to while the gpu may still be reading it.
 */
@Slf4j
class InterfaceBuffer
{
	private static final int PARTS = 3;

	private int pbo;
	private boolean persistent;

	// persistent only
	private IntBuffer mapped;
	private int partSize; // in pixels
	private int part;
	private final long[] fences = new long[PARTS];

	void init()
	{
		// core in GL 4.4, macOS doesn't have it
		init(GL.getCapabilities().glBufferStorage != 0);
	}

	void init(boolean persistent)
	{
		this.persistent = persistent;
		pbo = glGenBuffers();
	}

	void destroy()
	{
		free();
		glDeleteBuffers(pbo);
		pbo = 0;
	}

	/**
	 * Copy pixels to the texture, which must have at least the given size
	 */
	void upload(int[] pixels, int width, int height, int texture)
	{
		final int size = width * height;
		if (size == 0)
		{
			return;
		}

		if (persistent && partSize != size)
		{
			allocate(size);
		}

		if (persistent)
		{
			uploadPersistent(pixels, width, height, texture);
		}
		else
		{
			uploadStream(pixels, width, height, texture);
		}
	}

	private void uploadPersistent(int[] pixels, int width, int height, int texture)
	{
		awaitPart();

		final int offset = part * partSize;
		mapped.position(offset);
		mapped.put(pixels, 0, partSize);

		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
		transfer(width, height, texture, (long) offset * Integer.BYTES);
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);

		fences[part] = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
		part = (part + 1) % PARTS;
	}

	private void uploadStream(int[] pixels, int width, int height, int texture)
	{
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
		glBufferData(GL_PIXEL_UNPACK_BUFFER, (long) width * height * Integer.BYTES, GL_STREAM_DRAW);
		ByteBuffer buffer = glMapBuffer(GL_PIXEL_UNPACK_BUFFER, GL_WRITE_ONLY);
		if (buffer != null)
		{
			buffer
				.asIntBuffer()
				.put(pixels, 0, width * height);
			glUnmapBuffer(GL_PIXEL_UNPACK_BUFFER);
			transfer(width, height, texture, 0);
		}
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
	}

	private static void transfer(int width, int height, int texture, long offset)
	{
		glBindTexture(GL_TEXTURE_2D, texture);
		glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, offset);
		glBindTexture(GL_TEXTURE_2D, 0);
	}

	/**
	 * Wait until the gpu no longer reads from the current part. This only blocks if the gpu is
	 * {@link #PARTS} frames behind.
	 */
	private void awaitPart()
	{
		final long fence = fences[part];
		if (fence == 0)
		{
			return;
		}

		int status;
		do
		{
			status = glClientWaitSync(fence, GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L);
		}
		while (status == GL_TIMEOUT_EXPIRED);

		if (status == GL_WAIT_FAILED)
		{
			glFinish();
		}

		glDeleteSync(fence);
		fences[part] = 0;
	}

	private void allocate(int size)
	{
		// The storage can't be resized. Transfers which are still pending keep the old buffer alive.
		free();
		glDeleteBuffers(pbo);
		pbo = glGenBuffers();

		final int flags = GL_MAP_WRITE_BIT | GL_MAP_PERSISTENT_BIT | GL_MAP_COHERENT_BIT;
		final long bytes = (long) size * Integer.BYTES * PARTS;
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
		glBufferStorage(GL_PIXEL_UNPACK_BUFFER, bytes, flags);
		ByteBuffer buffer = glMapBufferRange(GL_PIXEL_UNPACK_BUFFER, 0, bytes, flags);
		glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);

		if (buffer == null)
		{
			log.warn("unable to map persistent interface buffer (size: {} err: {})", bytes, glGetError());
			// storage is immutable, so the fallback needs a new buffer
			glDeleteBuffers(pbo);
			pbo = glGenBuffers();
			persistent = false;
			return;
		}

		mapped = buffer.asIntBuffer();
		partSize = size;
	}

	private void free()
	{
		for (int i = 0; i < PARTS; ++i)
		{
			if (fences[i] != 0)
			{
				glDeleteSync(fences[i]);
				fences[i] = 0;
			}
		}

		mapped = null; // deleting the buffer unmaps it
		partSize = 0;
		part = 0;
	}
}
