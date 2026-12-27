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
package perflab.workload;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldArea;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;
import perflab.sim.Reflect;
import perflab.sim.SimClient;
import perflab.sim.SimModel;
import perflab.sim.SimNpc;

public final class SceneWorkloads
{
	private static final int CAMERA_STEP = 37;

	private SceneWorkloads()
	{
	}

	static LocalPoint[] points(WorldView wv, int count, long seed)
	{
		Random rnd = new Random(seed);
		LocalPoint[] out = new LocalPoint[count];
		for (int i = 0; i < count; i++)
		{
			out[i] = new LocalPoint((44 + rnd.nextInt(16)) * 128 + 64, (44 + rnd.nextInt(16)) * 128 + 64, wv);
		}
		return out;
	}

	static NPC[] npcs(WorldView wv, int count, int faces)
	{
		LocalPoint[] at = points(wv, count, 3);
		NPC[] out = new NPC[count];
		for (int i = 0; i < count; i++)
		{
			out[i] = SimNpc.create(wv, at[i], SimModel.create(faces, i % 8), i * 131 & 2047);
		}
		return out;
	}

	/**
	 * Project tiles to screen polygons while the camera turns.
	 */
	public static Workload tilePolys(int tiles)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		LocalPoint[] points = points(client.getTopLevelWorldView(), tiles, 1);
		return step ->
		{
			client.orbit(step * CAMERA_STEP);
			long sum = 0;
			for (LocalPoint p : points)
			{
				Polygon poly = Perspective.getCanvasTilePoly(client, p);
				if (poly != null)
				{
					for (int i = 0; i < poly.npoints; i++)
					{
						sum = sum * 31 + poly.xpoints[i] * 4099L + poly.ypoints[i];
					}
				}
			}
			return sum;
		};
	}

	/**
	 * Project tiles and draw them, as tile marker overlays do.
	 */
	public static Workload tileOverlay(int tiles)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		LocalPoint[] points = points(client.getTopLevelWorldView(), tiles, 1);
		Color color = new Color(255, 200, 0, 200);
		Color fill = new Color(0, 0, 0, 50);
		Stroke stroke = new BasicStroke(2);
		return step ->
		{
			client.orbit(step * CAMERA_STEP);
			Graphics2D g = Canvas.graphics(client.canvas());
			for (LocalPoint p : points)
			{
				Polygon poly = Perspective.getCanvasTilePoly(client, p);
				if (poly != null)
				{
					OverlayUtil.renderPolygon(g, poly, color, fill, stroke);
				}
			}
			g.dispose();
			return client.canvas();
		};
	}

	/**
	 * Draw tile markers the way OverlayRenderer does: antialiased and clipped to the canvas, onto the premultiplied
	 * interface layer of the GPU plugin, which is empty again in each frame. The camera is still or turns every frame.
	 */
	public static Workload tileMarkers(int tiles, boolean moving)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		LocalPoint[] points = points(client.getTopLevelWorldView(), tiles, 1);
		BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB_PRE);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		Rectangle canvas = new Rectangle(0, 0, 1920, 1080);
		List<Rectangle> drawn = new ArrayList<>();
		Color color = new Color(255, 200, 0, 200);
		Color fill = new Color(0, 0, 0, 50);
		Stroke stroke = new BasicStroke(2);
		return step ->
		{
			client.orbit(moving ? step * CAMERA_STEP : 0);
			Polygon[] polygons = new Polygon[points.length];
			for (int i = 0; i < points.length; i++)
			{
				polygons[i] = Perspective.getCanvasTilePoly(client, points[i]);
			}
			// clear only what was drawn, or clearing the canvas would take longer than drawing
			for (Rectangle r : drawn)
			{
				for (int y = r.y; y < r.y + r.height; y++)
				{
					Arrays.fill(pixels, y * 1920 + r.x, y * 1920 + r.x + r.width, 0);
				}
			}
			drawn.clear();
			for (Polygon poly : polygons)
			{
				if (poly != null)
				{
					Rectangle r = poly.getBounds();
					r.grow(6, 6);
					if (r.intersects(canvas))
					{
						drawn.add(r.intersection(canvas));
					}
				}
			}
			Graphics2D g = Canvas.graphics(image);
			g.setClip(canvas);
			for (Polygon poly : polygons)
			{
				if (poly != null)
				{
					OverlayUtil.renderPolygon(g, poly, color, fill, stroke);
				}
			}
			g.dispose();
			return image;
		};
	}

	/**
	 * Compute the hover shape of {@code count} models.
	 */
	public static Workload clickboxes(int count, int faces)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		WorldView wv = client.getTopLevelWorldView();
		LocalPoint[] points = points(wv, count, 5);
		SimModel model = SimModel.create(faces, 1);
		return step ->
		{
			client.orbit(step * CAMERA_STEP);
			Shape[] shapes = new Shape[count];
			for (int i = 0; i < count; i++)
			{
				shapes[i] = Perspective.getClickbox(client, wv, model, i * 131 & 2047, points[i].getX(), points[i].getY(), -20);
			}
			return shapes;
		};
	}

	/**
	 * Outline {@code count} NPCs straight into the canvas pixels.
	 */
	public static Workload outlines(int count, int faces, int width, int feather)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		NPC[] npcs = npcs(client.getTopLevelWorldView(), count, faces);
		ModelOutlineRenderer renderer = Reflect.construct(ModelOutlineRenderer.class, client);
		return step ->
		{
			client.orbit(step * CAMERA_STEP);
			for (NPC npc : npcs)
			{
				renderer.drawOutline(npc, width, Color.CYAN, feather);
			}
			return client.canvas();
		};
	}

	/**
	 * Check movement between adjacent tiles for {@code count} areas in all directions.
	 */
	public static Workload pathing(int count)
	{
		WorldView wv = SimClient.create(1, 1, true).getTopLevelWorldView();
		WorldArea[] areas = new WorldArea[count];
		Random rnd = new Random(9);
		for (int i = 0; i < count; i++)
		{
			areas[i] = new WorldArea(3210 + rnd.nextInt(80), 3210 + rnd.nextInt(80), 1 + i % 3, 1 + i % 3, 0);
		}
		return step ->
		{
			int open = 0;
			for (WorldArea a : areas)
			{
				for (int d = 0; d < 9; d++)
				{
					if (a.canTravelInDirection(wv, d % 3 - 1, d / 3 - 1))
					{
						open++;
					}
				}
			}
			return open;
		};
	}
}
