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

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/** Minimal PNG writer, so that the bundled runtime does not need java.desktop. */
class Png
{
	/** @param pixels top row first, as 0xAABBGGRR */
	static void write(Path file, int width, int height, int[] pixels) throws IOException
	{
		ByteArrayOutputStream raw = new ByteArrayOutputStream();
		try (DeflaterOutputStream z = new DeflaterOutputStream(raw))
		{
			byte[] row = new byte[1 + width * 3];
			for (int y = 0; y < height; ++y)
			{
				for (int x = 0; x < width; ++x)
				{
					int p = pixels[y * width + x];
					row[1 + x * 3] = (byte) p;
					row[2 + x * 3] = (byte) (p >> 8);
					row[3 + x * 3] = (byte) (p >> 16);
				}
				z.write(row);
			}
		}
		ByteArrayOutputStream head = new ByteArrayOutputStream();
		DataOutputStream h = new DataOutputStream(head);
		h.writeInt(width);
		h.writeInt(height);
		h.write(new byte[]{8, 2, 0, 0, 0});

		try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(file)))
		{
			out.writeLong(0x89504E470D0A1A0AL);
			chunk(out, "IHDR", head.toByteArray());
			chunk(out, "IDAT", raw.toByteArray());
			chunk(out, "IEND", new byte[0]);
		}
	}

	private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException
	{
		CRC32 crc = new CRC32();
		crc.update(type.getBytes("US-ASCII"));
		crc.update(data);
		out.writeInt(data.length);
		out.writeBytes(type);
		out.write(data);
		out.writeInt((int) crc.getValue());
	}
}
