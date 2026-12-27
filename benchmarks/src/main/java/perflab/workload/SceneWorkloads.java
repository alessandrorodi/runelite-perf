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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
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
import net.runelite.api.model.Jarvis;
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
	public static Workload tilePolys(int tiles, boolean gpu)
	{
		SimClient client = SimClient.create(1920, 1080, gpu);
		LocalPoint[] points = points(client.getTopLevelWorldView(), tiles, 1);
		return step ->
		{
			client.view(step, CAMERA_STEP);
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
			client.view(step, CAMERA_STEP);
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
	 * Outline shapes with every kind of stroke, then draw with whatever state that left behind.
	 */
	public static Workload polygonStyles(boolean gpu)
	{
		BufferedImage image = new BufferedImage(400, 300, gpu ? BufferedImage.TYPE_INT_ARGB_PRE : BufferedImage.TYPE_INT_RGB);
		Stroke[] strokes = {new BasicStroke(1), new BasicStroke(2), new BasicStroke(5), new BasicStroke(0.5f),
			new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND),
			new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 4}, 0)};
		Color[] colors = {Color.CYAN, new Color(255, 0, 0, 90), Color.WHITE};
		Color[] fills = {new Color(0, 0, 0, 50), new Color(0, 0, 0, 0), new Color(20, 90, 200)};
		return step ->
		{
			int size = 20 + step % 60;
			Shape[] shapes = {
				new Polygon(new int[]{30, 30 + size, 50 + size, 40}, new int[]{40, 30, 30 + size, 50 + size}, 4),
				new Rectangle(150, 40, size, size / 2),
				new Ellipse2D.Double(250.5, 40.25, size, size),
				new Polygon(new int[]{-20, 40, 10}, new int[]{200, 230, 330}, 3), // partly outside
				new Polygon()
			};
			Graphics2D g = Canvas.graphics(image);
			if (step % 4 == 3)
			{
				g.setClip(null); // as when a plugin draws on an image of its own
			}
			g.setStroke(new BasicStroke(1 + step % 4));
			// the same shapes twice, because a candidate may remember them
			for (int i = 0; i < 2 * shapes.length; i++)
			{
				OverlayUtil.renderPolygon(g, shapes[i % shapes.length], colors[(step + i) % 3], fills[(step / 3 + i) % 3],
					strokes[(step + i) % strokes.length]);
				g.drawLine(150, 150 + i * 12, 350, 155 + i * 12);
			}
			g.dispose();
			return image;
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
			client.view(moving ? step : 0, CAMERA_STEP);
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
	public static Workload clickboxes(int count, int faces, boolean gpu)
	{
		SimClient client = SimClient.create(1920, 1080, gpu);
		WorldView wv = client.getTopLevelWorldView();
		LocalPoint[] points = points(wv, count, 5);
		SimModel model = SimModel.create(faces, 1);
		return step ->
		{
			client.view(step, CAMERA_STEP);
			model.animate(step);
			Shape[] shapes = new Shape[count];
			for (int i = 0; i < count; i++)
			{
				shapes[i] = Perspective.getClickbox(client, wv, model, i * 131 & 2047, points[i].getX(), points[i].getY(), -20);
			}
			return shapes;
		};
	}

	/**
	 * Project {@code count} models and wrap each in its convex hull, as the client does for the
	 * default highlight of NPCs and objects.
	 */
	public static Workload hulls(int count, int faces, boolean gpu)
	{
		SimClient client = SimClient.create(1920, 1080, gpu);
		WorldView wv = client.getTopLevelWorldView();
		LocalPoint[] points = points(wv, count, 5);
		SimModel model = SimModel.create(faces, 1);
		return step ->
		{
			client.view(step, CAMERA_STEP);
			model.animate(step);
			Shape[] shapes = new Shape[count];
			for (int i = 0; i < count; i++)
			{
				shapes[i] = hull(client, wv, model, points[i], i * 131 & 2047);
			}
			return shapes;
		};
	}

	/**
	 * Highlight {@code count} NPCs, which move with the camera every {@code still} frames: compute a shape for each and draw it
	 * the way OverlayRenderer does, antialiased and clipped to the canvas, onto the premultiplied
	 * interface layer of the GPU plugin.
	 */
	public static Workload highlights(int count, int faces, String kind, int still)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		WorldView wv = client.getTopLevelWorldView();
		LocalPoint[] points = points(wv, count, 5);
		SimModel model = SimModel.create(faces, 1);
		BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB_PRE);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		Rectangle canvas = new Rectangle(0, 0, 1920, 1080);
		Rectangle[] drawn = new Rectangle[count];
		Color color = Color.CYAN;
		Color fill = new Color(0, 255, 255, 20);
		Stroke stroke = new BasicStroke(2);
		return step ->
		{
			client.view(step / still, CAMERA_STEP);
			model.animate(step / still);
			// clear only what was drawn, or that would take longer than drawing
			for (Rectangle r : drawn)
			{
				for (int y = r == null ? 0 : r.y; r != null && y < r.y + r.height; y++)
				{
					Arrays.fill(pixels, y * 1920 + r.x, y * 1920 + r.x + r.width, 0);
				}
			}
			Graphics2D g = Canvas.graphics(image);
			for (int i = 0; i < count; i++)
			{
				Shape shape;
				switch (kind)
				{
					case "tile":
						shape = Perspective.getCanvasTilePoly(client, points[i]);
						break;
					case "clickbox":
						shape = Perspective.getClickbox(client, wv, model, i * 131 & 2047, points[i].getX(), points[i].getY(), -20);
						break;
					default:
						shape = hull(client, wv, model, points[i], i * 131 & 2047);
				}
				drawn[i] = null;
				if (shape != null)
				{
					Rectangle bounds = shape.getBounds();
					bounds.grow(12, 12);
					drawn[i] = bounds.intersects(canvas) ? bounds.intersection(canvas) : null;
					OverlayUtil.renderPolygon(g, shape, color, fill, stroke);
				}
			}
			g.dispose();
			return image;
		};
	}

	private static Shape hull(SimClient client, WorldView wv, SimModel model, LocalPoint at, int orientation)
	{
		int vertices = model.getVerticesCount();
		int[] x = new int[vertices];
		int[] y = new int[vertices];
		Perspective.modelToCanvas(client, wv, vertices, at.getX(), at.getY(), -20, orientation,
			model.getVerticesX(), model.getVerticesZ(), model.getVerticesY(), x, y);
		return Jarvis.convexHull(x, y);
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
			client.view(step, CAMERA_STEP);
			for (NPC npc : npcs)
			{
				((SimModel) npc.getModel()).animate(step);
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
			long open = 0;
			for (WorldArea a : areas)
			{
				for (int d = 0; d < 9; d++)
				{
					open = open * 31 + (a.canTravelInDirection(wv, d % 3 - 1, d / 3 - 1) ? 1 : 2);
				}
			}
			return open;
		};
	}

	/**
	 * Check sight lines between pairs of areas.
	 */
	public static Workload lineOfSight(int count)
	{
		WorldView wv = SimClient.create(1, 1, true).getTopLevelWorldView();
		WorldArea[] areas = new WorldArea[count + 1];
		Random rnd = new Random(10);
		for (int i = 0; i <= count; i++)
		{
			areas[i] = new WorldArea(3240 + rnd.nextInt(16), 3240 + rnd.nextInt(16), 1 + i % 3, 1 + i % 3, 0);
		}
		return step ->
		{
			long visible = 0;
			for (int i = 0; i < count; i++)
			{
				visible = visible * 31 + (areas[i].hasLineOfSightTo(wv, areas[i + 1]) ? 1 : 2);
			}
			return visible;
		};
	}

	/**
	 * Find where text and images attached to tiles belong on screen.
	 */
	public static Workload labelPositions(int tiles, boolean gpu)
	{
		SimClient client = SimClient.create(1920, 1080, gpu);
		LocalPoint[] points = points(client.getTopLevelWorldView(), tiles, 2);
		BufferedImage icon = new BufferedImage(24, 18, BufferedImage.TYPE_INT_ARGB);
		return step ->
		{
			client.view(step, CAMERA_STEP);
			Graphics2D g = client.canvas().createGraphics();
			StringBuilder out = new StringBuilder();
			for (int i = 0; i < points.length; i++)
			{
				out.append(Perspective.getTileHeight(client, points[i], 0)).append(' ')
					.append(Perspective.localToCanvas(client, points[i], 0, i)).append(' ')
					.append(Perspective.getCanvasTextLocation(client, g, points[i], "Label " + i, i)).append(' ')
					.append(Perspective.getCanvasImageLocation(client, points[i], icon, i)).append('\n');
			}
			g.dispose();
			return out.toString();
		};
	}
}
