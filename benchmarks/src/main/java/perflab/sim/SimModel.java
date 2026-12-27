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
import net.runelite.api.AABB;
import net.runelite.api.Model;

/**
 * A generated body: a lumpy ellipsoid with the requested number of faces. It contains no game assets.
 */
public abstract class SimModel implements Model
{
	protected static final int POSES = 4;

	private final float[][][] poses = new float[POSES][][];
	private final AABB[] boxes = new AABB[POSES];
	private int id;
	private float[] vx;
	private float[] vy;
	private float[] vz;
	private int[] i1;
	private int[] i2;
	private int[] i3;
	private int[] colors;
	private byte[] transparencies;
	private AABB aabb;

	public static SimModel create(int faces, long seed)
	{
		return create(SimModel.class, faces, seed);
	}

	protected static <T extends SimModel> T create(Class<T> type, int faces, long seed)
	{
		T m = Stubs.create(type);
		((SimModel) m).id = (int) seed;
		((SimModel) m).generate(faces, new Random(seed));
		return m;
	}

	public int id()
	{
		return id;
	}

	private void generate(int targetFaces, Random rnd)
	{
		int segments = Math.max(4, (int) Math.round(Math.sqrt(targetFaces / 2d)));
		int rings = Math.max(2, targetFaces / (2 * segments));
		int vertices = (rings + 1) * segments;
		int faces = rings * segments * 2;
		vx = new float[vertices];
		vy = new float[vertices];
		vz = new float[vertices];
		for (int r = 0, v = 0; r <= rings; r++)
		{
			double phi = Math.PI * r / rings;
			for (int s = 0; s < segments; s++, v++)
			{
				double theta = 2 * Math.PI * s / segments;
				double lump = 0.8 + rnd.nextDouble() * 0.4;
				vx[v] = (int) (40 * Math.sin(phi) * Math.cos(theta) * lump);
				vz[v] = (int) (40 * Math.sin(phi) * Math.sin(theta) * lump);
				vy[v] = (int) (-100 + 100 * Math.cos(phi) * lump);
			}
		}
		i1 = new int[faces];
		i2 = new int[faces];
		i3 = new int[faces];
		colors = new int[faces];
		transparencies = new byte[faces];
		int f = 0;
		for (int r = 0; r < rings; r++)
		{
			for (int s = 0; s < segments; s++)
			{
				int a = r * segments + s;
				int b = r * segments + (s + 1) % segments;
				int c = a + segments;
				int d = b + segments;
				f = face(f, a, c, b, rnd);
				f = face(f, b, c, d, rnd);
			}
		}
		float[][] rest = {vx.clone(), vy.clone(), vz.clone()};
		for (int p = 0; p < POSES; p++)
		{
			poses[p] = new float[3][vertices];
			for (int v = 0; v < vertices; v++)
			{
				poses[p][0][v] = rest[0][v] + (v + p) % 3 * p;
				poses[p][1][v] = rest[1][v] - (v + p) % 5 * p;
				poses[p][2][v] = rest[2][v] + (v + p) % 4 * p;
			}
			boxes[p] = new Box(poses[p]);
		}
		animate(0);
	}

	/**
	 * Move to another pose by overwriting the vertex arrays, as the client does with its own.
	 * The model and its arrays keep their identity, which is what catches a cache keyed on them.
	 */
	public void animate(int step)
	{
		int p = step & POSES - 1;
		System.arraycopy(poses[p][0], 0, vx, 0, vx.length);
		System.arraycopy(poses[p][1], 0, vy, 0, vy.length);
		System.arraycopy(poses[p][2], 0, vz, 0, vz.length);
		aabb = boxes[p];
	}

	private int face(int f, int a, int b, int c, Random rnd)
	{
		i1[f] = a;
		i2[f] = b;
		i3[f] = c;
		// -2 marks a hidden face, 254 and up a fully transparent one
		colors[f] = rnd.nextInt(50) == 0 ? -2 : rnd.nextInt(65536);
		transparencies[f] = (byte) (rnd.nextInt(50) == 0 ? 254 : 0);
		return f + 1;
	}

	@Override
	public int getVerticesCount()
	{
		return vx.length;
	}

	@Override
	public float[] getVerticesX()
	{
		return vx;
	}

	@Override
	public float[] getVerticesY()
	{
		return vy;
	}

	@Override
	public float[] getVerticesZ()
	{
		return vz;
	}

	@Override
	public int getFaceCount()
	{
		return i1.length;
	}

	@Override
	public int[] getFaceIndices1()
	{
		return i1;
	}

	@Override
	public int[] getFaceIndices2()
	{
		return i2;
	}

	@Override
	public int[] getFaceIndices3()
	{
		return i3;
	}

	@Override
	public int[] getFaceColors3()
	{
		return colors;
	}

	@Override
	public byte[] getFaceTransparencies()
	{
		return transparencies;
	}

	@Override
	public boolean useBoundingBox()
	{
		return false;
	}

	@Override
	public AABB getAABB(int orientation)
	{
		return aabb;
	}

	private static final class Box implements AABB
	{
		private final int[] center = new int[3];
		private final int[] extreme = new int[3];

		private Box(float[]... axes)
		{
			for (int i = 0; i < 3; i++)
			{
				float min = Float.MAX_VALUE;
				float max = -Float.MAX_VALUE;
				for (float v : axes[i])
				{
					min = Math.min(min, v);
					max = Math.max(max, v);
				}
				center[i] = (int) (min + max) / 2;
				extreme[i] = (int) Math.ceil((max - min) / 2) + 1;
			}
		}

		@Override
		public int getCenterX()
		{
			return center[0];
		}

		@Override
		public int getCenterY()
		{
			return center[1];
		}

		@Override
		public int getCenterZ()
		{
			return center[2];
		}

		@Override
		public int getExtremeX()
		{
			return extreme[0];
		}

		@Override
		public int getExtremeY()
		{
			return extreme[1];
		}

		@Override
		public int getExtremeZ()
		{
			return extreme[2];
		}
	}
}
