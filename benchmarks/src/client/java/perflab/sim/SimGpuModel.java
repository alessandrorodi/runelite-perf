/*
 * Copyright (c) 2026, runelite-perf contributors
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
package perflab.sim;

import java.util.Random;

/**
 * A body with everything the GPU uploader reads: textures, translucency, draw order and tint.
 */
public abstract class SimGpuModel extends SimModel
{
	private int[] colors1;
	private int[] colors2;
	private int[] colors3;
	private byte[] alphas;
	private byte[] priorities;
	private byte[] biases;
	private short[] textures;
	private byte[] textureFaces;
	private final int[][] textureIndices = new int[3][8];
	private byte tint;
	private int radius;

	/**
	 * @param textured the share of faces that have a texture
	 */
	public static SimGpuModel create(int faces, double textured, long seed)
	{
		SimGpuModel m = SimModel.create(SimGpuModel.class, faces, seed);
		m.decorate(textured, new Random(seed));
		return m;
	}

	private void decorate(double textured, Random rnd)
	{
		int faces = getFaceCount();
		colors1 = rnd.ints(faces, 0, 65536).toArray();
		colors2 = rnd.ints(faces, 0, 65536).toArray();
		// -1 marks a flat face, -2 a hidden one
		colors3 = rnd.ints(faces, 0, 65536).map(c -> c % 100 < 20 ? -1 : c % 100 < 23 ? -2 : c).toArray();
		// Real models leave out the arrays they do not need.
		alphas = id() % 2 == 0 ? new byte[faces] : null;
		biases = id() % 3 == 0 ? new byte[faces] : null;
		priorities = id() % 4 == 3 ? null : new byte[faces];
		textures = textured > 0 ? new short[faces] : null;
		textureFaces = textured > 0 ? new byte[faces] : null;
		tint = (byte) (id() % 5 == 0 ? 40 : 0);
		for (int[] indices : textureIndices)
		{
			for (int i = 0; i < indices.length; i++)
			{
				indices[i] = rnd.nextInt(getVerticesCount());
			}
		}
		for (int f = 0; f < faces; f++)
		{
			if (alphas != null && rnd.nextInt(5) == 0)
			{
				alphas[f] = (byte) rnd.nextInt(256);
			}
			if (biases != null)
			{
				biases[f] = (byte) rnd.nextInt(12);
			}
			if (priorities != null)
			{
				priorities[f] = (byte) rnd.nextInt(12);
			}
			if (textures != null)
			{
				boolean has = rnd.nextDouble() < textured;
				textures[f] = (short) (has ? rnd.nextInt(100) : -1);
				textureFaces[f] = (byte) (has && rnd.nextInt(3) > 0 ? rnd.nextInt(8) : -1);
			}
		}
		// Bounds every pose: the sorter indexes an array by distance from the centre.
		double max = 0;
		for (int step = 0; step < POSES; step++)
		{
			animate(step);
			for (int v = 0; v < getVerticesCount(); v++)
			{
				float x = getVerticesX()[v];
				float y = getVerticesY()[v];
				float z = getVerticesZ()[v];
				max = Math.max(max, Math.sqrt(x * x + y * y + z * z));
			}
		}
		radius = (int) max + 4;
	}

	@Override
	public int[] getFaceColors1()
	{
		return colors1;
	}

	@Override
	public int[] getFaceColors2()
	{
		return colors2;
	}

	@Override
	public int[] getFaceColors3()
	{
		return colors3;
	}

	@Override
	public byte[] getFaceTransparencies()
	{
		return alphas;
	}

	@Override
	public byte getTransparency()
	{
		return 0;
	}

	@Override
	public byte[] getFaceRenderPriorities()
	{
		return priorities;
	}

	@Override
	public byte[] getFaceBias()
	{
		return biases;
	}

	@Override
	public short[] getFaceTextures()
	{
		return textures;
	}

	@Override
	public byte[] getTextureFaces()
	{
		return textureFaces;
	}

	@Override
	public int[] getTexIndices1()
	{
		return textureIndices[0];
	}

	@Override
	public int[] getTexIndices2()
	{
		return textureIndices[1];
	}

	@Override
	public int[] getTexIndices3()
	{
		return textureIndices[2];
	}

	@Override
	public byte getOverrideAmount()
	{
		return tint;
	}

	@Override
	public byte getOverrideHue()
	{
		return 20;
	}

	@Override
	public byte getOverrideSaturation()
	{
		return 5;
	}

	@Override
	public byte getOverrideLuminance()
	{
		return 90;
	}

	@Override
	public int getRadius()
	{
		return radius;
	}

	@Override
	public int getDiameter()
	{
		return radius * 2 + 4;
	}
}
