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
package perflab.sim;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.worldmap.WorldMap;
import net.runelite.api.worldmap.WorldMapData;

/**
 * A client with an open world map: the map itself, and the widgets that lie on top of it.
 */
public abstract class SimWorldMap implements Client, WorldMap, WorldMapData
{
	public final BufferedImage canvas = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB_PRE);
	public final Box map = box(100, 60, 1700, 900);
	public final Box overview = box(110, 700, 250, 200);
	public final Box surfaceSelector = box(700, 940, 200, 20);
	public final Box tooltip = box(0, 0, 10, 10);
	private final Box bottomBar = box(100, 960, 1700, 30);

	public int x;
	public int y;
	public float zoom;
	public Point mouse;

	public static SimWorldMap create()
	{
		return Stubs.create(SimWorldMap.class);
	}

	private static Box box(int x, int y, int width, int height)
	{
		Box box = Stubs.create(Box.class);
		box.bounds.setBounds(x, y, width, height);
		return box;
	}

	@Override
	public Widget getWidget(int componentId)
	{
		switch (componentId)
		{
			case InterfaceID.Worldmap.MAP_CONTAINER:
				return map;
			case InterfaceID.Worldmap.BOTTOM_GRAPHIC0:
				return bottomBar;
			case InterfaceID.Worldmap.OVERVIEW_CONTAINER:
				return overview;
			case InterfaceID.Worldmap.MAPLIST_BOX_GRAPHIC0:
				return surfaceSelector;
			case InterfaceID.Worldmap.TOOLTIP:
				return tooltip;
			default:
				return null;
		}
	}

	@Override
	public WorldMap getWorldMap()
	{
		return this;
	}

	@Override
	public WorldMapData getWorldMapData()
	{
		return this;
	}

	@Override
	public boolean surfaceContainsPosition(int x, int y)
	{
		return y < 4200;
	}

	@Override
	public Point getWorldMapPosition()
	{
		return new Point(x, y);
	}

	@Override
	public float getWorldMapZoom()
	{
		return zoom;
	}

	@Override
	public int getCanvasWidth()
	{
		return canvas.getWidth();
	}

	@Override
	public int getCanvasHeight()
	{
		return canvas.getHeight();
	}

	@Override
	public Point getMouseCanvasPosition()
	{
		return mouse;
	}

	public abstract static class Box implements Widget
	{
		public final Rectangle bounds = new Rectangle();
		public boolean hidden;

		@Override
		public Rectangle getBounds()
		{
			return new Rectangle(bounds);
		}

		@Override
		public boolean isHidden()
		{
			return hidden;
		}

		@Override
		public Widget setHidden(boolean hidden)
		{
			this.hidden = hidden;
			return this;
		}

		@Override
		public Widget setHasListener(boolean hasListener)
		{
			return this;
		}

		@Override
		public void setOnTimerListener(Object... args)
		{
		}
	}
}
