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

import java.nio.IntBuffer;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import static org.lwjgl.opengl.GL33C.*;

/**
 * A generated scene: rolling ground, solid objects and roofs, in upstream's zone vertex format and
 * upstream's {@link Zone} objects. Everything comes from a fixed seed. The number of faces per zone is
 * a guess, not taken from the game.
 */
class SyntheticScene
{
	static final int TEXTURES = 64;
	static final int LEVELS = 4;

	final int size; // zones per side
	final int faces; // faces per zone
	final Zone[][] zones;
	final Set<Integer> hiddenRoofs = new HashSet<>();
	long totalFaces;

	private final Random random = new Random(7);
	private GpuIntBuffer out;
	private int written;

	SyntheticScene(int size, int faces)
	{
		this.size = size;
		this.faces = faces;
		zones = new Zone[size][size];
		for (int x = 0; x < size; ++x)
		{
			for (int z = 0; z < size; ++z)
			{
				zones[x][z] = build(x, z);
			}
		}
		// roofs near the player are hidden, which splits those zones into several ranges
		for (int id = 1; id < size * size; id += 3)
		{
			hiddenRoofs.add(id);
		}
	}

	/** Generates zones without a GL context, for {@link #generate}. */
	private SyntheticScene(int size, int faces, Zone[][] zones)
	{
		this.size = size;
		this.faces = faces;
		this.zones = zones;
	}

	/** The contents of {@code count} different zones, in heap memory. */
	static ZoneData[] generate(int count, int faces, int alphaFaces)
	{
		SyntheticScene opaque = new SyntheticScene(count, faces, null);
		SyntheticScene alpha = new SyntheticScene(count, alphaFaces, null);
		ZoneData[] out = new ZoneData[count];
		for (int i = 0; i < count; ++i)
		{
			Zone zone = new Zone();
			IntBuffer vb = IntBuffer.allocate(faces * 3 * Zone.VERT_SIZE / 4);
			opaque.fill(zone, vb, i, i);
			IntBuffer vba = IntBuffer.allocate(alphaFaces * 3 * Zone.VERT_SIZE / 4);
			alpha.out = new GpuIntBuffer(vba);
			alpha.written = 0;
			while (alpha.written < alphaFaces)
			{
				alpha.blob(i, i, -300, 100, alphaFaces - alpha.written);
			}
			for (int v = 2; v < vba.capacity(); v += Zone.VERT_SIZE / 4)
			{
				vba.put(v, vba.get(v) | 120 << 24); // half transparent
			}
			out[i] = new ZoneData(zone, vb.array(), vba.array());
		}
		return out;
	}

	static class ZoneData
	{
		final int[] opaque, alpha;
		private final Zone layout;

		private ZoneData(Zone layout, int[] opaque, int[] alpha)
		{
			this.layout = layout;
			this.opaque = opaque;
			this.alpha = alpha;
		}

		void copyLayout(Zone to)
		{
			to.levelOffsets = layout.levelOffsets;
			to.rids = layout.rids;
			to.roofStart = layout.roofStart;
			to.roofEnd = layout.roofEnd;
		}
	}

	void free()
	{
		for (Zone[] row : zones)
		{
			for (Zone z : row)
			{
				z.free();
			}
		}
	}

	private Zone build(int zx, int zz)
	{
		Zone zone = new Zone();
		VBO vbo = new VBO(faces * 3 * Zone.VERT_SIZE);
		vbo.init(GL_STATIC_DRAW);
		vbo.map();
		zone.init(vbo, null);
		fill(zone, vbo.vb, zx, zz);
		zone.unmap();
		zone.initialized = true;
		return zone;
	}

	private void fill(Zone zone, IntBuffer vb, int zx, int zz)
	{
		out = new GpuIntBuffer(vb);
		written = 0;

		boolean roof = (zx + zz) % 2 == 0;
		int roofFaces = roof ? faces / 10 : 0;
		zone.rids = new int[LEVELS][0];
		zone.roofStart = new int[LEVELS][0];
		zone.roofEnd = new int[LEVELS][0];

		ground(zx, zz);
		int perLevel = (faces - roofFaces - written) / 3;
		for (int level = 0; level < LEVELS; ++level)
		{
			if (level > 0 && roof)
			{
				int start = vb.position();
				int end = written + roofFaces / 3;
				while (written < end)
				{
					blob(zx, zz, -500 - level * 60, 260, end - written);
				}
				zone.rids[level] = new int[]{1 + zx * size + zz};
				zone.roofStart[level] = new int[]{start};
				zone.roofEnd[level] = new int[]{vb.position()};
			}
			int end = level == 3 ? faces : written + (level == 0 ? perLevel * 2 : perLevel / 3);
			while (written < end)
			{
				blob(zx, zz, -level * 120, 60 + random.nextInt(140), Math.min(end - written, 60 + random.nextInt(400)));
			}
			zone.levelOffsets[level] = vb.position();
		}
		totalFaces += written;
	}

	static int height(int x, int z)
	{
		return (int) (90 * Math.sin(x / 900d) + 70 * Math.cos(z / 700d));
	}

	private void ground(int zx, int zz)
	{
		for (int tx = 0; tx < 8; ++tx)
		{
			for (int tz = 0; tz < 8; ++tz)
			{
				int x0 = tx << 7, z0 = tz << 7, x1 = x0 + 128, z1 = z0 + 128;
				int bx = zx << 10, bz = zz << 10;
				int sw = height(bx + x0, bz + z0), se = height(bx + x1, bz + z0);
				int nw = height(bx + x0, bz + z1), ne = height(bx + x1, bz + z1);
				int tex = random.nextInt(8) == 0 ? 1 + random.nextInt(TEXTURES) : 0;
				int base = tex > 0 ? 0 : (18 + random.nextInt(4)) << 10 | 4 << 7;
				int a = base | 40 + random.nextInt(30), b = base | 40 + random.nextInt(30);
				face(x0, sw, z0, x1, se, z0, x0, nw, z1, a, a, b, tex, 0, 0, 255, 0, 0, 255);
				face(x1, ne, z1, x0, nw, z1, x1, se, z0, b, b, a, tex, 255, 255, 0, 255, 255, 0);
			}
		}
	}

	/** A closed, lumpy, sphere-like object with at most {@code maxFaces} faces. */
	private void blob(int zx, int zz, int lift, int radius, int maxFaces)
	{
		int cx = random.nextInt(1024), cz = random.nextInt(1024);
		int cy = height((zx << 10) + cx, (zz << 10) + cz) + lift - radius / 2;
		int rows = Math.max(3, (int) Math.sqrt(maxFaces / 4d)), cols = rows * 2;
		int tex = random.nextInt(6) == 0 ? 1 + random.nextInt(TEXTURES) : 0;
		int hue = tex > 0 ? 0 : random.nextInt(64) << 10 | random.nextInt(8) << 7;
		int bias = random.nextInt(4) << 16;
		double squash = 0.6 + random.nextDouble();
		int seed = random.nextInt();

		int left = maxFaces;
		for (int r = 0; r < rows; ++r)
		{
			for (int c = 0; c < cols && left >= 2; ++c, left -= 2)
			{
				int[] p = new int[12];
				int[] col = new int[4];
				for (int i = 0; i < 4; ++i)
				{
					int rr = r + (i >> 1), cc = (c + (i & 1)) % cols;
					double phi = Math.PI * rr / rows, th = 2 * Math.PI * cc / cols;
					double lump = rr == 0 || rr == rows ? 1 : 0.8 + 0.4 * ((seed * 31 + rr * 17 + cc * 101) * 0x9E3779B9 >>> 24) / 255d;
					p[i * 3] = cx + (int) (radius * lump * Math.sin(phi) * Math.cos(th));
					p[i * 3 + 1] = cy - (int) (radius * squash * lump * Math.cos(phi));
					p[i * 3 + 2] = cz + (int) (radius * lump * Math.sin(phi) * Math.sin(th));
					col[i] = hue | bias | 20 + (int) (80 * (1 + Math.cos(phi)) / 2);
				}
				face(p[0], p[1], p[2], p[6], p[7], p[8], p[3], p[4], p[5], col[0], col[2], col[1], tex, 0, 0, 0, 255, 255, 0);
				face(p[9], p[10], p[11], p[3], p[4], p[5], p[6], p[7], p[8], col[3], col[1], col[2], tex, 255, 255, 255, 0, 0, 255);
			}
		}
		while (left-- > 0)
		{
			// pad with a small face, so that every zone has exactly the requested number
			face(cx, cy - radius * 2, cz, cx, cy - radius * 2, cz + 8, cx + 8, cy - radius * 2, cz, hue | 60, hue | 60, hue | 60, 0, 0, 0, 0, 0, 0, 0);
		}
	}

	private void face(int x1, int y1, int z1, int x2, int y2, int z2, int x3, int y3, int z3,
		int c1, int c2, int c3, int tex, int u1, int v1, int u2, int v2, int u3, int v3)
	{
		out.put22224(x1, y1, z1, c1);
		out.put2222(tex, u1, v1, 0);
		out.put22224(x2, y2, z2, c2);
		out.put2222(tex, u2, v2, 0);
		out.put22224(x3, y3, z3, c3);
		out.put2222(tex, u3, v3, 0);
		written++;
	}

	static Set<Integer> none()
	{
		return Collections.emptySet();
	}
}
