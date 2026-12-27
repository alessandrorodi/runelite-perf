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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One camera position: its projection and the zones it can see. */
class View
{
	final int drawDistance;
	final float x, y, z, pitch, yaw;
	final float[] projection;
	/** Visible zones as {x, z}, in scene order. */
	final List<int[]> visible = new ArrayList<>();
	/** The same zones, nearest first. */
	final List<int[]> nearestFirst;

	View(int step, int steps, int width, int height, int size, int offset, int drawDistance)
	{
		this.drawDistance = drawDistance;
		double t = 2 * Math.PI * step / steps;
		yaw = (float) (t * 2);
		pitch = (float) (0.35 + 0.25 * Math.sin(t * 3)); // from near the horizon to well above it
		// orbit a point near the middle of the scene
		double tx = 6656 + 900 * Math.sin(t), tz = 6656 + 900 * Math.cos(t);
		double dist = 1400;
		x = (float) (tx + Math.sin(yaw) * Math.cos(pitch) * dist);
		z = (float) (tz - Math.cos(yaw) * Math.cos(pitch) * dist);
		y = (float) (SyntheticScene.height((int) tx, (int) tz) - 200 - Math.sin(pitch) * dist);

		// as in GpuPlugin.preSceneDrawToplevel; the zoom follows the window height, as in the client
		float scale = height * 0.9f;
		projection = Mat4.scale(scale, scale, 1);
		Mat4.mul(projection, Mat4.projection(width, height, 50));
		Mat4.mul(projection, Mat4.rotateX(pitch));
		Mat4.mul(projection, Mat4.rotateY(yaw));
		Mat4.mul(projection, Mat4.translate(-x, -y, -z));

		int cx = (int) x >> 7, cz = (int) z >> 7;
		for (int zx = 0; zx < size; ++zx)
		{
			for (int zz = 0; zz < size; ++zz)
			{
				int tileX = (zx - offset) * 8, tileZ = (zz - offset) * 8;
				boolean near = tileX + 8 > cx - drawDistance && tileX <= cx + drawDistance
					&& tileZ + 8 > cz - drawDistance && tileZ <= cz + drawDistance;
				if (near && inView((zx - offset) << 10, (zz - offset) << 10))
				{
					visible.add(new int[]{zx, zz});
				}
			}
		}
		nearestFirst = new ArrayList<>(visible);
		nearestFirst.sort(Comparator.comparingDouble(v ->
			Math.hypot(((v[0] - offset) << 10) + 512 - x, ((v[1] - offset) << 10) + 512 - z)));
	}

	private boolean inView(int bx, int bz)
	{
		int left = 0, right = 0, top = 0, bottom = 0, behind = 0;
		for (int i = 0; i < 8; ++i)
		{
			float px = bx + ((i & 1) == 0 ? -300 : 1324);
			float py = (i & 2) == 0 ? -1400 : 300;
			float pz = bz + ((i & 4) == 0 ? -300 : 1324);
			float cx = row(0, px, py, pz), cy = row(1, px, py, pz), cw = row(3, px, py, pz);
			left += cx < -cw ? 1 : 0;
			right += cx > cw ? 1 : 0;
			bottom += cy < -cw ? 1 : 0;
			top += cy > cw ? 1 : 0;
			behind += cw <= 0 ? 1 : 0;
		}
		return left < 8 && right < 8 && top < 8 && bottom < 8 && behind < 8;
	}

	private float row(int r, float px, float py, float pz)
	{
		return projection[r] * px + projection[4 + r] * py + projection[8 + r] * pz + projection[12 + r];
	}
}
