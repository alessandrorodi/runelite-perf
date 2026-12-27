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
import java.util.Arrays;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL33C.*;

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

	/** The plugin's InterfaceBuffer, built from the working tree. */
	static class Plugin extends InterfaceUpload
	{
		private final InterfaceBuffer buffer = new InterfaceBuffer();

		Plugin(int width, int height, boolean persistent)
		{
			super(width, height);
			buffer.init(persistent);
		}

		@Override
		void upload(int[] pixels)
		{
			buffer.upload(pixels, width, height, texture);
		}

		@Override
		void free()
		{
			super.free();
			buffer.destroy();
		}
	}

	/**
	 * Uses one InterfaceBuffer the way a session does: many frames without waiting for the GPU, size
	 * changes, and a plugin restart. Every frame goes to a texture of its own, and all of them are
	 * compared afterwards, so a part that is overwritten while the GPU still reads it shows up.
	 */
	static boolean survivesSession(boolean persistent)
	{
		int[][] sizes = {{765, 503}, {1920, 1080}, {1921, 1080}, {1, 1}, {1080, 1920}, {1920, 1080}};
		int frames = 12;
		InterfaceBuffer buffer = new InterfaceBuffer();
		boolean same = true;
		for (int start = 0; start < 2; ++start)
		{
			buffer.init(persistent);
			for (int[] size : sizes)
			{
				InterfaceUpload[] targets = new InterfaceUpload[frames];
				for (int f = 0; f < frames; ++f)
				{
					targets[f] = new Upstream(size[0], size[1]);
				}
				int[] pixels = new int[size[0] * size[1] + 100]; // the client's array can be larger
				for (int f = 0; f < frames; ++f)
				{
					Arrays.fill(pixels, 0x01020304 * (f + 1));
					pixels[size[0] * size[1] - 1] = f;
					buffer.upload(pixels, size[0], size[1], targets[f].texture);
				}
				for (int f = 0; f < frames; ++f)
				{
					Arrays.fill(pixels, 0x01020304 * (f + 1));
					pixels[size[0] * size[1] - 1] = f;
					same &= Arrays.equals(targets[f].read(), Arrays.copyOf(pixels, size[0] * size[1]));
					targets[f].free();
				}
			}
			buffer.destroy();
		}
		return same;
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
