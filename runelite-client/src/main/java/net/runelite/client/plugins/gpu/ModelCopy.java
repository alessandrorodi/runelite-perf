/*
 * Copyright (c) 2026, runelite-perf contributors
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

import net.runelite.api.Model;

/**
 * A {@link ModelData} which owns its arrays, and reuses them for the next model
 */
class ModelCopy extends ModelData
{
	private float[] vertexXCopy = new float[0];
	private float[] vertexYCopy = new float[0];
	private float[] vertexZCopy = new float[0];
	private int[] indices1Copy = new int[0];
	private int[] indices2Copy = new int[0];
	private int[] indices3Copy = new int[0];
	private int[] color1Copy = new int[0];
	private int[] color2Copy = new int[0];
	private int[] color3Copy = new int[0];
	private byte[] transparenciesCopy = new byte[0];
	private byte[] biasCopy = new byte[0];
	private byte[] textureFacesCopy = new byte[0];
	private short[] texturesCopy = new short[0];
	private int[] texIndices1Copy = new int[0];
	private int[] texIndices2Copy = new int[0];
	private int[] texIndices3Copy = new int[0];

	void copy(Model model)
	{
		wrap(model);

		vertexX = vertexXCopy = copy(vertexX, vertexCount, vertexXCopy);
		vertexY = vertexYCopy = copy(vertexY, vertexCount, vertexYCopy);
		vertexZ = vertexZCopy = copy(vertexZ, vertexCount, vertexZCopy);
		indices1 = indices1Copy = copy(indices1, faceCount, indices1Copy);
		indices2 = indices2Copy = copy(indices2, faceCount, indices2Copy);
		indices3 = indices3Copy = copy(indices3, faceCount, indices3Copy);
		color1 = color1Copy = copy(color1, faceCount, color1Copy);
		color2 = color2Copy = copy(color2, faceCount, color2Copy);
		color3 = color3Copy = copy(color3, faceCount, color3Copy);
		if (transparencies != null)
		{
			transparencies = transparenciesCopy = copy(transparencies, faceCount, transparenciesCopy);
		}
		if (bias != null)
		{
			bias = biasCopy = copy(bias, faceCount, biasCopy);
		}
		if (textureFaces != null)
		{
			textureFaces = textureFacesCopy = copy(textureFaces, faceCount, textureFacesCopy);
		}
		if (textures != null)
		{
			textures = texturesCopy = copy(textures, faceCount, texturesCopy);
		}
		texIndices1 = texIndices1Copy = copy(texIndices1, texIndices1 == null || textureFaces == null ? 0 : texIndices1.length, texIndices1Copy);
		texIndices2 = texIndices2Copy = copy(texIndices2, texIndices2 == null || textureFaces == null ? 0 : texIndices2.length, texIndices2Copy);
		texIndices3 = texIndices3Copy = copy(texIndices3, texIndices3 == null || textureFaces == null ? 0 : texIndices3.length, texIndices3Copy);
	}

	private static float[] copy(float[] src, int len, float[] dst)
	{
		if (dst.length < len)
		{
			dst = new float[len + (len >> 1)];
		}
		if (len > 0)
		{
			System.arraycopy(src, 0, dst, 0, len);
		}
		return dst;
	}

	private static int[] copy(int[] src, int len, int[] dst)
	{
		if (dst.length < len)
		{
			dst = new int[len + (len >> 1)];
		}
		if (len > 0)
		{
			System.arraycopy(src, 0, dst, 0, len);
		}
		return dst;
	}

	private static short[] copy(short[] src, int len, short[] dst)
	{
		if (dst.length < len)
		{
			dst = new short[len + (len >> 1)];
		}
		if (len > 0)
		{
			System.arraycopy(src, 0, dst, 0, len);
		}
		return dst;
	}

	private static byte[] copy(byte[] src, int len, byte[] dst)
	{
		if (dst.length < len)
		{
			dst = new byte[len + (len >> 1)];
		}
		if (len > 0)
		{
			System.arraycopy(src, 0, dst, 0, len);
		}
		return dst;
	}
}
