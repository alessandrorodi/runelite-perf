/*
 * Copyright (c) 2026, RuneLite Perf contributors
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
package net.runelite.client.ui.overlay.worldmap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.worldmap.WorldMap;
import net.runelite.api.worldmap.WorldMapData;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.mockito.ArgumentMatchers.anyInt;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class WorldMapOverlayTest
{
	private static final Rectangle MAP = new Rectangle(20, 10, 200, 100);
	private static final int RED = Color.RED.getRGB();

	@Mock
	private Client client;
	@Mock
	private WorldMap worldMap;
	@Mock
	private WorldMapData worldMapData;
	@Mock
	private Widget map;
	@Mock
	private Widget bottomBar;
	@Mock
	private Widget overview;
	@Mock
	private Widget tooltip;

	private final WorldMapPointManager manager = new WorldMapPointManager();
	private WorldMapOverlay overlay;

	@Before
	public void before() throws ReflectiveOperationException
	{
		lenient().when(client.getWidget(InterfaceID.Worldmap.MAP_CONTAINER)).thenReturn(map);
		lenient().when(client.getWidget(InterfaceID.Worldmap.BOTTOM_GRAPHIC0)).thenReturn(bottomBar);
		lenient().when(client.getWidget(InterfaceID.Worldmap.OVERVIEW_CONTAINER)).thenReturn(overview);
		lenient().when(client.getWidget(InterfaceID.Worldmap.TOOLTIP)).thenReturn(tooltip);
		lenient().when(map.getBounds()).thenAnswer(i -> new Rectangle(MAP));
		lenient().when(overview.isHidden()).thenReturn(true);
		lenient().when(client.getCanvasWidth()).thenReturn(300);
		lenient().when(client.getCanvasHeight()).thenReturn(150);
		lenient().when(client.getMouseCanvasPosition()).thenReturn(new Point(0, 0));
		lenient().when(client.getWorldMap()).thenReturn(worldMap);
		lenient().when(worldMap.getWorldMapData()).thenReturn(worldMapData);
		lenient().when(worldMap.getWorldMapZoom()).thenReturn(4f);
		lenient().when(worldMap.getWorldMapPosition()).thenReturn(new Point(3200, 3200));
		lenient().when(worldMapData.surfaceContainsPosition(anyInt(), anyInt())).thenReturn(true);

		final var constructor = WorldMapOverlay.class.getDeclaredConstructor(Client.class, WorldMapPointManager.class);
		constructor.setAccessible(true);
		overlay = constructor.newInstance(client, manager);
	}

	/**
	 * Icons have to be cut off at the edges of the map, not left out, and those next to the map left out
	 */
	@Test
	public void testDrawsIconsAcrossTheEdges()
	{
		for (int dx = -60; dx <= 60; ++dx)
		{
			for (int dy = -20; dy <= 20; dy += dx == -25 || dx == 25 || dx == 0 ? 1 : 20)
			{
				manager.removeIf(p -> true);
				final WorldPoint location = new WorldPoint(3200 + dx, 3200 + dy, 0);
				manager.add(new WorldMapPoint(location, icon(17)));

				final Point center = overlay.mapWorldPointToGraphicsPoint(location);
				final Rectangle expected = MAP.intersection(new Rectangle(center.getX() - 8, center.getY() - 8, 17, 17));
				assertDrawn("offset " + dx + ", " + dy, expected);
			}
		}
	}

	@Test
	public void testClipFollowsOverview()
	{
		final WorldPoint location = new WorldPoint(3200, 3200, 0);
		manager.add(new WorldMapPoint(location, icon(17)));
		final Point center = overlay.mapWorldPointToGraphicsPoint(location);
		final Rectangle icon = new Rectangle(center.getX() - 8, center.getY() - 8, 17, 17);

		assertDrawn("hidden", icon);

		lenient().when(overview.isHidden()).thenReturn(false);
		lenient().when(overview.getBounds()).thenReturn(new Rectangle(icon.x - 50, 0, 55, 150));
		assertDrawn("shown", new Rectangle(icon.x + 5, icon.y, 12, 17));

		lenient().when(overview.getBounds()).thenReturn(new Rectangle(icon.x - 50, 0, 60, 150));
		assertDrawn("moved", new Rectangle(icon.x + 10, icon.y, 7, 17));

		lenient().when(overview.isHidden()).thenReturn(true);
		assertDrawn("hidden again", icon);
	}

	@Test
	public void testImagePaintedLater()
	{
		final WorldPoint location = new WorldPoint(3200, 3200, 0);
		final BufferedImage image = new BufferedImage(17, 17, BufferedImage.TYPE_INT_ARGB);
		manager.add(new WorldMapPoint(location, image));
		assertDrawn("empty", new Rectangle());

		// a single pixel, almost transparent
		image.setRGB(16, 16, 0x01ffffff);
		final Point center = overlay.mapWorldPointToGraphicsPoint(location);
		assertEquals(0x01ffffff, render().getRGB(center.getX() + 8, center.getY() + 8));
	}

	@Test
	public void testTooltipOfEmptyImage()
	{
		final WorldPoint location = new WorldPoint(3200, 3200, 0);
		final WorldMapPoint point = new WorldMapPoint(location, new BufferedImage(17, 17, BufferedImage.TYPE_INT_ARGB));
		point.setTooltip("Tooltip");
		manager.add(point);

		render();
		verify(tooltip, never()).setHidden(true);

		final Point center = overlay.mapWorldPointToGraphicsPoint(location);
		lenient().when(client.getMouseCanvasPosition()).thenReturn(new Point(center.getX() - 8, center.getY() + 8));
		render();
		verify(tooltip).setHidden(true);
	}

	@Test
	public void testSnapsToEdge()
	{
		final WorldMapPoint point = new WorldMapPoint(new WorldPoint(4000, 3200, 0), icon(17));
		point.setSnapToEdge(true);
		manager.add(point);

		final int y = overlay.mapWorldPointToGraphicsPoint(point.getWorldPoint()).getY();
		// the right edge of the map, moved in by half of the icon
		assertDrawn("snapped", new Rectangle(MAP.x + MAP.width - 8 - 8, y - 8, 17, 17));
		assertEquals(true, point.isCurrentlyEdgeSnapped());
	}

	private void assertDrawn(String message, Rectangle expected)
	{
		final BufferedImage canvas = render();
		for (int y = 0; y < canvas.getHeight(); ++y)
		{
			for (int x = 0; x < canvas.getWidth(); ++x)
			{
				assertEquals(message + " at " + x + ", " + y,
					expected.contains(x, y) ? RED : 0, canvas.getRGB(x, y));
			}
		}
	}

	private BufferedImage render()
	{
		final BufferedImage canvas = new BufferedImage(300, 150, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = canvas.createGraphics();
		overlay.render(graphics);
		graphics.dispose();
		return canvas;
	}

	private static BufferedImage icon(int size)
	{
		final BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.RED);
		graphics.fillRect(0, 0, size, size);
		graphics.dispose();
		return image;
	}
}
