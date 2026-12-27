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
import net.runelite.api.CollisionData;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.Constants;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;

/**
 * A top-level world with rolling terrain and scattered walls.
 */
public abstract class SimWorldView implements WorldView
{
	private static final int SIZE = Constants.SCENE_SIZE;
	private static final int EXTENDED = Constants.EXTENDED_SCENE_SIZE;

	private int[][][] heights;
	private byte[][][] settings;
	private CollisionData[] collision;
	private SimScene scene;

	static SimWorldView create(long seed)
	{
		SimWorldView wv = Stubs.create(SimWorldView.class);
		Random rnd = new Random(seed);
		wv.heights = new int[Constants.MAX_Z][SIZE + 1][SIZE + 1];
		wv.settings = new byte[Constants.MAX_Z][SIZE][SIZE];
		wv.collision = new CollisionData[Constants.MAX_Z];
		for (int z = 0; z < Constants.MAX_Z; z++)
		{
			int[][] flags = new int[SIZE][SIZE];
			for (int x = 0; x <= SIZE; x++)
			{
				for (int y = 0; y <= SIZE; y++)
				{
					wv.heights[z][x][y] = (int) (-240 * z + 60 * Math.sin(x / 7d) * Math.cos(y / 9d)) - rnd.nextInt(8);
				}
			}
			for (int i = 0; i < SIZE * SIZE / 12; i++)
			{
				flags[rnd.nextInt(SIZE)][rnd.nextInt(SIZE)] |= CollisionDataFlag.BLOCK_MOVEMENT_FULL
					| CollisionDataFlag.BLOCK_LINE_OF_SIGHT_FULL;
				flags[rnd.nextInt(SIZE)][rnd.nextInt(SIZE)] |= CollisionDataFlag.BLOCK_MOVEMENT_EAST
					| CollisionDataFlag.BLOCK_LINE_OF_SIGHT_EAST;
			}
			wv.collision[z] = () -> flags;
		}
		wv.scene = Stubs.create(SimScene.class);
		wv.scene.extendedSettings = new byte[Constants.MAX_Z][EXTENDED][EXTENDED];
		return wv;
	}

	@Override
	public int getId()
	{
		return WorldView.TOPLEVEL;
	}

	@Override
	public boolean isTopLevel()
	{
		return true;
	}

	@Override
	public Scene getScene()
	{
		return scene;
	}

	@Override
	public CollisionData[] getCollisionMaps()
	{
		return collision;
	}

	@Override
	public int getPlane()
	{
		return 0;
	}

	@Override
	public int[][][] getTileHeights()
	{
		return heights;
	}

	@Override
	public byte[][][] getTileSettings()
	{
		return settings;
	}

	@Override
	public int getTileHeight(int x, int y, int plane)
	{
		int sx = x >> 7;
		int sy = y >> 7;
		if (sx < 0 || sy < 0 || sx >= SIZE || sy >= SIZE)
		{
			return 0;
		}
		int fx = x & 127;
		int fy = y & 127;
		int[][] h = heights[plane];
		int south = h[sx][sy] * (128 - fx) + h[sx + 1][sy] * fx >> 7;
		int north = h[sx][sy + 1] * (128 - fx) + h[sx + 1][sy + 1] * fx >> 7;
		return south * (128 - fy) + north * fy >> 7;
	}

	@Override
	public int getSizeX()
	{
		return SIZE;
	}

	@Override
	public int getSizeY()
	{
		return SIZE;
	}

	@Override
	public int getBaseX()
	{
		return 3200;
	}

	@Override
	public int getBaseY()
	{
		return 3200;
	}

	public abstract static class SimScene implements Scene
	{
		private byte[][][] extendedSettings;
		private Tile[][][] tiles;

		@Override
		public Tile[][][] getTiles()
		{
			if (tiles == null)
			{
				tiles = new Tile[Constants.MAX_Z][SIZE][SIZE];
				for (int x = 0; x < SIZE; x++)
				{
					for (int y = 0; y < SIZE; y++)
					{
						SimTile tile = Stubs.create(SimTile.class);
						tile.location = new Point(x, y);
						tiles[0][x][y] = tile;
					}
				}
			}
			return tiles;
		}

		@Override
		public byte[][][] getExtendedTileSettings()
		{
			return extendedSettings;
		}
	}

	public abstract static class SimTile implements Tile
	{
		private Point location;

		@Override
		public int getPlane()
		{
			return 0;
		}

		@Override
		public Point getSceneLocation()
		{
			return location;
		}
	}
}
