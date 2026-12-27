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
package perflab.workload;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;
import net.runelite.api.Point;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.worldmap.WorldMapOverlay;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;
import perflab.sim.Reflect;
import perflab.sim.SimWorldMap;

/**
 * Workloads for the overlays of single plugins.
 */
public final class PluginWorkloads
{
	private PluginWorkloads()
	{
	}

	/**
	 * Draw the points of the open world map while it is dragged around. Most points are only there
	 * for their tooltip and have an empty image, as with the default settings of the world map plugin.
	 */
	public static Workload worldMap(int points)
	{
		return worldMap(points, false);
	}

	/**
	 * @param state whether to return what the overlay did other than drawing, instead of the canvas
	 */
	static Workload worldMap(int points, boolean state)
	{
		SimWorldMap client = SimWorldMap.create();
		WorldMapPointManager manager = new WorldMapPointManager();
		WorldMapOverlay overlay = Reflect.construct(WorldMapOverlay.class, client, manager);
		BufferedImage empty = icon(17, null);
		BufferedImage small = icon(17, Color.ORANGE);
		BufferedImage large = icon(25, new Color(0x8000ff80, true));
		loadFonts();
		StringBuilder events = new StringBuilder();
		Random random = new Random(3);
		for (int i = 0; i < points; i++)
		{
			// a third of the points are underground, which is a different map
			WorldPoint location = new WorldPoint(1100 + random.nextInt(2800),
				2500 + random.nextInt(1650) + (i % 3 == 0 ? 6400 : 0), 0);
			WorldMapPoint point = i % 400 == 7
				? new SnappingPoint(location, small, large, events)
				: new WorldMapPoint(location, i % 5 == 0 ? small : i % 23 == 0 ? large : empty);
			if (i % 23 == 0)
			{
				point.setImagePoint(new Point(3, 24));
			}
			point.setTooltip(i % 7 == 0 ? null : "Point " + i + "<br>Level " + i % 99);
			point.setName("Point " + i);
			point.setJumpOnClick(i % 11 == 0);
			manager.add(point);
		}
		return step ->
		{
			int view = step / 64;
			client.zoom = new float[]{4, 1.5f, 8, 3, 2}[view % 5];
			client.x = 2400 + (int) (900 * Math.sin(step / 40.));
			client.y = 3300 + (int) (500 * Math.cos(step / 25.));
			client.overview.hidden = view % 3 == 2;
			client.overview.bounds.width = 250 + view % 4 * 20;
			client.surfaceSelector.hidden = view % 3 != 0;
			client.map.bounds.height = 900 - view % 2 * 100;
			client.mouse = new Point(step * 37 % 1920, step * 23 % 1080);

			Graphics2D graphics = client.canvas.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			overlay.render(graphics);
			graphics.dispose();
			if (!state)
			{
				return client.canvas;
			}
			WorldMapPoint hovered = Reflect.get(overlay, "hoveredPoint");
			String result = events + " " + client.tooltip.hidden + " " + (hovered == null ? null : hovered.getName());
			events.setLength(0);
			return result;
		};
	}

	/**
	 * The first text takes as long as thousands of frames. The client has drawn some long before the
	 * map opens, so without this it would count against the version that gets to a tooltip first.
	 */
	private static void loadFonts()
	{
		Graphics2D graphics = icon(17, null).createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setFont(FontManager.getRunescapeFont());
		graphics.drawString("a", 2, 12);
		graphics.drawRect(1, 1, 10, 10);
		graphics.dispose();
	}

	private static BufferedImage icon(int size, Color color)
	{
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		if (color != null)
		{
			Graphics2D graphics = image.createGraphics();
			graphics.setColor(color);
			graphics.fillOval(1, 1, size - 2, size - 2);
			graphics.dispose();
		}
		return image;
	}

	/**
	 * Stays at the edge of the map when it is outside of it, and changes its image there
	 */
	private static class SnappingPoint extends WorldMapPoint
	{
		private final BufferedImage inside;
		private final BufferedImage snapped;
		private final StringBuilder events;

		SnappingPoint(WorldPoint location, BufferedImage inside, BufferedImage snapped, StringBuilder events)
		{
			super(location, inside);
			this.inside = inside;
			this.snapped = snapped;
			this.events = events;
			setSnapToEdge(true);
			setImagePoint(new Point(8, 17));
		}

		@Override
		public void onEdgeSnap()
		{
			events.append("snap ").append(getName()).append(' ');
			setImage(snapped);
			setImagePoint(null);
		}

		@Override
		public void onEdgeUnsnap()
		{
			events.append("unsnap ").append(getName()).append(' ');
			setImage(inside);
			setImagePoint(new Point(8, 17));
		}
	}
}
