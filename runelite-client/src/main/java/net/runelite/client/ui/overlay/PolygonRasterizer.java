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
package net.runelite.client.ui.overlay;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Draws outlined and filled polygons which were also drawn in an earlier frame, without rasterizing them again.
 *
 * <p>Most polygons are tiles or objects in the scene, so while the camera is still, they are the same in each
 * frame. Their coverage, which Java2D computes for each pixel to antialias them, is kept and blended again.
 * This gives the same pixels. Keeping it costs more than drawing the polygon once, so the first few times a
 * polygon is drawn by Java2D. Otherwise it would be wasted on polygons which are drawn twice in the same frame
 * while the camera moves, or which stay in place for two frames because it moves slowly.
 */
final class PolygonRasterizer extends PixelRasterizer
{
	private static final int MAX_ENTRIES = 1024;
	private static final int MAX_SIZE = 512;
	private static final int MAX_POINTS = 64;
	private static final int MAX_POSITION = 4096;
	private static final int MIN_DRAWS = 4;

	private static final Map<Key, CachedPolygon> cache = new LinkedHashMap<>(16, .75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<Key, CachedPolygon> eldest)
		{
			return size() > MAX_ENTRIES;
		}
	};

	private static BufferedImage scratch;

	private final CachedPolygon entry;
	private final Color color, fillColor;

	private PolygonRasterizer(CachedPolygon entry, Color color, Color fillColor)
	{
		this.entry = entry;
		this.color = color;
		this.fillColor = fillColor;
	}

	/**
	 * Draw the outline of a polygon, and then its inside, if that was done before.
	 *
	 * @return false if nothing was drawn
	 */
	static boolean render(Graphics2D graphics, Shape shape, Color color, Color fillColor, Stroke stroke)
	{
		if (shape.getClass() != Polygon.class
			|| stroke.getClass() != BasicStroke.class
			|| color == null || fillColor == null // Java2D keeps the previous color
			|| graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING) != RenderingHints.VALUE_ANTIALIAS_ON
			|| !isSupported(graphics))
		{
			return false;
		}

		final Polygon polygon = (Polygon) shape;
		final BasicStroke basicStroke = (BasicStroke) stroke;
		// Java2D widens strokes which are thinner than a pixel. They are rare, so leave them to it.
		if (basicStroke.getLineWidth() < 1f
			|| polygon.npoints < 3 || polygon.npoints > MAX_POINTS)
		{
			return false;
		}

		final AffineTransform transform = graphics.getTransform();
		final CachedPolygon entry = find(polygon, basicStroke, (int) transform.getTranslateX(), (int) transform.getTranslateY());
		if (entry == null)
		{
			return false;
		}

		// Java2D computes coverage slightly differently for shapes which are partially clipped
		final int x = entry.x - (int) transform.getTranslateX();
		final int y = entry.y - (int) transform.getTranslateY();
		final Rectangle clip = graphics.getClipBounds();
		if (clip == null || !clip.contains(x, y, entry.width, entry.height))
		{
			return false;
		}

		new PolygonRasterizer(entry, color, fillColor).draw(graphics, x, y, entry.width, entry.height);
		return true;
	}

	/**
	 * Overlays are drawn on the client thread, but nothing prevents plugins from drawing elsewhere too
	 */
	@Nullable
	private static synchronized CachedPolygon find(Polygon polygon, BasicStroke stroke, int tx, int ty)
	{
		final Key key = new Key(polygon, stroke, tx, ty);
		CachedPolygon entry = cache.get(key);
		if (entry == null)
		{
			entry = new CachedPolygon();
			cache.put(key, entry);
		}

		if (entry.outline == null && (++entry.draws < MIN_DRAWS || !entry.compute(key)))
		{
			return null;
		}
		return entry;
	}

	@Override
	protected void rasterize()
	{
		blend(entry.outline, premultiply(color));
		blend(entry.inside, premultiply(fillColor));
	}

	private void blend(Coverage coverage, int src)
	{
		final int[] runs = coverage.runs;
		for (int i = 0; i < runs.length; i += Coverage.RUN_SIZE)
		{
			final int x = entry.x + runs[i];
			final int y = entry.y + runs[i + 1];
			final int length = runs[i + 2];
			final int offset = runs[i + 3];
			if (offset == Coverage.SOLID)
			{
				blendSolid(x, x + length, y, src);
			}
			else
			{
				blendCoverage(x, x + length, y, src, coverage.partial, offset);
			}
		}
	}

	private static final class Key
	{
		private final int[] points; // x and y of each point, in device space
		private final BasicStroke stroke;
		private final int hash;

		private Key(Polygon polygon, BasicStroke stroke, int tx, int ty)
		{
			this.points = new int[polygon.npoints * 2];
			for (int i = 0; i < polygon.npoints; ++i)
			{
				points[i * 2] = polygon.xpoints[i] + tx;
				points[i * 2 + 1] = polygon.ypoints[i] + ty;
			}
			this.stroke = stroke;
			this.hash = Arrays.hashCode(points) * 31 + Float.hashCode(stroke.getLineWidth());
		}

		@Override
		public int hashCode()
		{
			return hash;
		}

		@Override
		public boolean equals(Object o)
		{
			return o instanceof Key
				&& hash == ((Key) o).hash
				&& Arrays.equals(points, ((Key) o).points)
				&& stroke.equals(((Key) o).stroke);
		}
	}

	private static final class CachedPolygon
	{
		private int draws; // until coverage is computed
		private int x, y, width, height;
		private Coverage outline, inside;

		/**
		 * @return false if the polygon is too large to keep
		 */
		private boolean compute(Key key)
		{
			final Polygon polygon = new Polygon();
			for (int i = 0; i < key.points.length; i += 2)
			{
				polygon.addPoint(key.points[i], key.points[i + 1]);
			}

			final Rectangle bounds = polygon.getBounds();
			if (bounds.width > MAX_SIZE || bounds.height > MAX_SIZE)
			{
				return false;
			}

			// The stroke can extend further than its width at sharp corners
			bounds.add(key.stroke.createStrokedShape(polygon).getBounds());
			bounds.grow(2, 2);
			if (bounds.width > MAX_SIZE || bounds.height > MAX_SIZE)
			{
				return false;
			}

			x = bounds.x;
			y = bounds.y;
			width = bounds.width;
			height = bounds.height;

			// Coverage is rounded differently at another position, so compute it at the position where it is used
			final int right = x + width, bottom = y + height;
			if (x < 0 || y < 0 || right > MAX_POSITION || bottom > MAX_POSITION)
			{
				return false;
			}

			if (scratch == null || scratch.getWidth() < right || scratch.getHeight() < bottom)
			{
				scratch = new BufferedImage(
					Math.max(right, scratch == null ? 0 : scratch.getWidth()),
					Math.max(bottom, scratch == null ? 0 : scratch.getHeight()),
					BufferedImage.TYPE_BYTE_GRAY);
			}

			final Graphics2D graphics = scratch.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setColor(Color.WHITE);
			graphics.setStroke(key.stroke);
			graphics.draw(polygon);
			final Coverage outline = Coverage.take(scratch, bounds);
			graphics.fill(polygon);
			inside = Coverage.take(scratch, bounds);
			graphics.dispose();
			this.outline = outline;
			return true;
		}
	}

	/**
	 * The pixels which are at least partially covered by a shape
	 */
	private static final class Coverage
	{
		private static final int RUN_SIZE = 4;
		private static final int SOLID = -1;

		private int[] runs = new int[256]; // x, y, length, and offset in partial or SOLID
		private byte[] partial = new byte[512];

		/**
		 * Read the coverage from a shape drawn in white on a black image, and clear it
		 */
		private static Coverage take(BufferedImage image, Rectangle bounds)
		{
			final byte[] pixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
			final Coverage coverage = new Coverage();
			final int width = bounds.width;
			int runs = 0, partial = 0;
			for (int y = 0; y < bounds.height; ++y)
			{
				final int row = (bounds.y + y) * image.getWidth() + bounds.x;
				int x = 0;
				while (x < width)
				{
					final int alpha = pixels[row + x] & 0xff;
					if (alpha == 0)
					{
						++x;
						continue;
					}

					final int start = x;
					final int offset = alpha == 255 ? SOLID : partial;
					if (partial + width > coverage.partial.length)
					{
						coverage.partial = Arrays.copyOf(coverage.partial, coverage.partial.length * 2 + width);
					}
					for (int a = alpha; a != 0 && a == 255 == (alpha == 255); a = ++x < width ? pixels[row + x] & 0xff : 0)
					{
						if (alpha != 255)
						{
							coverage.partial[partial++] = (byte) a;
						}
					}

					if (runs == coverage.runs.length)
					{
						coverage.runs = Arrays.copyOf(coverage.runs, runs * 2);
					}
					coverage.runs[runs++] = start;
					coverage.runs[runs++] = y;
					coverage.runs[runs++] = x - start;
					coverage.runs[runs++] = offset;
				}
				Arrays.fill(pixels, row, row + width, (byte) 0);
			}
			coverage.runs = Arrays.copyOf(coverage.runs, runs);
			coverage.partial = Arrays.copyOf(coverage.partial, partial);
			return coverage;
		}
	}
}
