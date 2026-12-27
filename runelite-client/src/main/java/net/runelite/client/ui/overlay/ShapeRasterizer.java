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
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Draws outlined and filled shapes made of straight lines, with the same pixels as Java2D.
 *
 * <p>Java2D computes the coverage of every pixel in the bounds of a shape, and then blends them in tiles. For shapes
 * in the scene, nearly all of these pixels are either empty or entirely covered, so {@link ShapeCoverage} only visits
 * those at the edges.
 *
 * <p>While the camera is still, tiles and objects have the same shape in each frame, and so do NPCs until the next
 * frame of their animation. The coverage of a shape which is drawn again is kept, and only blended from then on.
 *
 * <p>{@link ShapeCoverage} doesn't match all versions of Java. On others, the coverage which is kept is taken from
 * Java2D. That costs more than drawing the shape once, so it is only done for shapes which stay for longer.
 */
final class ShapeRasterizer extends PixelRasterizer
{
	private static final int MAX_ENTRIES = 1024;
	private static final int MAX_CACHE_SIZE = 16 << 20; // in bytes
	private static final int MAX_SIZE = 512; // of shapes which are kept
	private static final int MAX_POSITION = 4096;

	private static final Map<Outline, CachedShape> cache = new LinkedHashMap<>(16, .75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<Outline, CachedShape> eldest)
		{
			if (size() <= MAX_ENTRIES)
			{
				return false;
			}
			spareKey = eldest.getKey();
			spareEntry = eldest.getValue();
			spareEntry.clear();
			return true;
		}
	};
	private static Outline spareKey; // of the shape which was removed last, or null
	private static CachedShape spareEntry;
	private static int cacheSize; // in bytes

	private static final int SPARES = 128;
	private static final int MAX_SPARE_SIZE = 16 << 10; // in bytes
	private static final int[][] spareRuns = new int[SPARES][]; // from shapes which were removed
	private static final byte[][] sparePartial = new byte[SPARES][];
	private static int nextSpare;

	private static final Outline key = new Outline(32); // reused, because most shapes are already in the cache
	private static final ShapeCoverage outline = new ShapeCoverage();
	private static final ShapeCoverage inside = new ShapeCoverage();
	private static final Path2D.Double path = new Path2D.Double();
	private static final Rectangle bounds = new Rectangle();
	private static final ShapeRasterizer rasterizer = new ShapeRasterizer();

	private static final boolean SAME_AS_JAVA = compareWithJava();
	private static final int MIN_DRAWS = SAME_AS_JAVA ? 2 : 4; // until the coverage of a shape is kept

	private static final int COLORS_BITS = 4;
	private static final int[][] colorCache = new int[1 << COLORS_BITS][];

	private static BufferedImage scratch;

	private PixelCoverage outlineCoverage, insideCoverage; // null for the shape which was loaded last
	private int color, fillColor; // premultiplied

	/**
	 * Draw the outline of a shape, and then its inside.
	 *
	 * @return false if nothing was drawn, and it has to be drawn by Java2D
	 */
	static synchronized boolean render(Graphics2D graphics, Shape shape, Color color, Color fillColor, Stroke stroke)
	{
		if (color == null || fillColor == null // Java2D keeps the previous color
			|| stroke.getClass() != BasicStroke.class
			|| ((BasicStroke) stroke).getLineWidth() < 1f // Java2D widens these
			|| shape instanceof Rectangle2D || shape instanceof Line2D // Java2D draws these in another way
			|| graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING) != RenderingHints.VALUE_ANTIALIAS_ON
			|| !isSupported(graphics))
		{
			return false;
		}

		// The coverage is different at another position, so compute it in device space
		final AffineTransform transform = graphics.getTransform();
		final int tx = (int) transform.getTranslateX();
		final int ty = (int) transform.getTranslateY();
		final Rectangle clip = graphics.getClipBounds();
		if (clip == null || !clip.contains(shape.getBounds()) // checked first, to not compute coverage for nothing
			|| !key.load(shape, tx, ty, (BasicStroke) stroke))
		{
			return false;
		}

		CachedShape entry = cache.get(key);
		if (entry == null)
		{
			entry = addToCache();
		}
		final boolean computed = entry.outline != null || entry.compute();
		limitCache();
		if (!computed)
		{
			return false;
		}

		// Java2D computes coverage slightly differently for shapes which are partially clipped
		bounds.setBounds(entry.bounds);
		bounds.translate(-tx, -ty);
		if (!clip.contains(bounds))
		{
			return false;
		}

		rasterizer.outlineCoverage = entry.outline;
		rasterizer.insideCoverage = entry.inside;
		rasterizer.color = premultiply(color);
		rasterizer.fillColor = premultiply(fillColor);
		rasterizer.draw(graphics, bounds.x, bounds.y, bounds.width, bounds.height);
		return true;
	}

	/**
	 * Add the shape in {@link #key} to the cache. While shapes change in every frame the cache is always full, so
	 * the objects of the shape this replaces are used for the next one.
	 */
	private static CachedShape addToCache()
	{
		Outline outline = spareKey;
		CachedShape entry = spareEntry;
		if (entry == null)
		{
			outline = new Outline(0);
			entry = new CachedShape();
		}
		spareKey = null;
		spareEntry = null;
		outline.set(key);
		cache.put(outline, entry);
		return entry;
	}

	/**
	 * Copy the coverage of the shape which was loaded last, to arrays of a similar size if there are any
	 */
	private static PixelCoverage keep(PixelCoverage coverage)
	{
		int[] runs = null;
		byte[] partial = null;
		for (int i = 0; i < SPARES && runs == null; ++i)
		{
			if (spareRuns[i] != null && isSimilar(spareRuns[i].length, coverage.runsLength))
			{
				runs = spareRuns[i];
				spareRuns[i] = null;
			}
		}
		for (int i = 0; i < SPARES && partial == null; ++i)
		{
			if (sparePartial[i] != null && isSimilar(sparePartial[i].length, coverage.partialLength))
			{
				partial = sparePartial[i];
				sparePartial[i] = null;
			}
		}
		return new PixelCoverage(coverage, runs, partial);
	}

	private static boolean isSimilar(int capacity, int length)
	{
		return capacity >= length && capacity <= length * 2;
	}

	private static void recycle(PixelCoverage coverage)
	{
		if (coverage.getSize() > MAX_SPARE_SIZE)
		{
			return;
		}
		spareRuns[nextSpare] = coverage.runs;
		sparePartial[nextSpare] = coverage.partial;
		nextSpare = (nextSpare + 1) % SPARES;
	}

	/**
	 * Remove the shapes which were not drawn for the longest time
	 */
	private static void limitCache()
	{
		while (cacheSize > MAX_CACHE_SIZE)
		{
			final Iterator<CachedShape> it = cache.values().iterator();
			it.next().clear();
			it.remove();
		}
	}

	/**
	 * Compute the coverage of the shape in {@link #key}
	 *
	 * @return false if the shape is not supported
	 */
	private static boolean loadCoverage()
	{
		inside.begin(key.windingRule);
		for (int i = 0; i < key.length; i += Outline.SEGMENT_SIZE)
		{
			inside.addSegment((int) key.segments[i], key.segments[i + 1], key.segments[i + 2]);
		}
		return inside.end() && outline.load(createStrokedShape().getPathIterator(null));
	}

	/**
	 * @return the outline of the shape in {@link #key}
	 */
	private static Shape createStrokedShape()
	{
		// Java2D moves points to the center of a pixel before it applies the stroke
		return key.stroke.createStrokedShape(key.toPath(true));
	}

	@Override
	protected void rasterize()
	{
		if (outlineCoverage != null)
		{
			blend(outlineCoverage, color);
			blend(insideCoverage, fillColor);
			return;
		}

		blend(outline, color);
		blend(inside, fillColor);
	}

	private void blend(ShapeCoverage coverage, int src)
	{
		if (!blend(coverage, getColors(src)))
		{
			blend(coverage.getCoverage(), src);
		}
	}

	/**
	 * @return the color multiplied with each coverage from 0 to 255
	 */
	private static int[] getColors(int src)
	{
		final int i = (src * 0x9e3779b9) >>> 32 - COLORS_BITS;
		int[] colors = colorCache[i];
		if (colors == null)
		{
			colors = colorCache[i] = new int[256];
		}
		if (colors[255] != src)
		{
			for (int j = 0; j < colors.length; ++j)
			{
				colors[j] = scale(src, j);
			}
		}
		return colors;
	}

	private void blend(PixelCoverage coverage, int src)
	{
		final int[] runs = coverage.runs;
		for (int i = 0; i < coverage.runsLength; i += PixelCoverage.RUN_SIZE)
		{
			final int x1 = runs[i];
			final int x2 = runs[i + 1];
			final int y = runs[i + 2];
			final int offset = runs[i + 3];
			if (offset == PixelCoverage.SOLID)
			{
				blendSolid(x1, x2, y, src);
			}
			else
			{
				blendCoverage(x1, x2, y, src, coverage.partial, offset);
			}
		}
	}

	private static boolean compareWithJava()
	{
		final int size = 64;
		final BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_BYTE_GRAY);
		final Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		final Random random = new Random(0);
		try
		{
			for (int i = 0; i < 8; ++i)
			{
				final Path2D.Double shape = new Path2D.Double();
				shape.moveTo(8 + random.nextInt(48), 8 + random.nextInt(48));
				for (int j = 0; j < 3; ++j)
				{
					shape.lineTo(8 + random.nextInt(48), 8 + random.nextInt(48));
				}
				shape.closePath();

				final BasicStroke stroke = new BasicStroke(1 + i / 4f);
				if (!key.load(shape, 0, 0, stroke) || !loadCoverage())
				{
					return false;
				}

				final Rectangle bounds = new Rectangle(size, size);
				graphics.setStroke(stroke);
				graphics.draw(shape);
				if (!PixelCoverage.take(image, bounds).matches(outline.getCoverage()))
				{
					return false;
				}
				graphics.fill(shape);
				if (!PixelCoverage.take(image, bounds).matches(inside.getCoverage()))
				{
					return false;
				}
			}
			return true;
		}
		finally
		{
			graphics.dispose();
		}
	}

	/**
	 * The points of a shape in device space, and the stroke it is drawn with
	 */
	private static final class Outline
	{
		private static final int SEGMENT_SIZE = 3;
		private static final double[] coords = new double[6];

		private double[] segments; // type, x, y
		private int length;
		private int windingRule;
		private BasicStroke stroke;
		private int hash;

		private Outline(int capacity)
		{
			segments = new double[capacity * SEGMENT_SIZE];
		}

		private void set(Outline other)
		{
			if (segments.length < other.length || segments.length > other.length * 2)
			{
				segments = Arrays.copyOf(other.segments, other.length);
			}
			else
			{
				System.arraycopy(other.segments, 0, segments, 0, other.length);
			}
			length = other.length;
			windingRule = other.windingRule;
			stroke = other.stroke;
			hash = other.hash;
		}

		/**
		 * @return false if the shape has curves
		 */
		private boolean load(Shape shape, int tx, int ty, BasicStroke stroke)
		{
			final PathIterator it = shape.getPathIterator(null);
			long hash = 0;
			int length = 0;
			for (; !it.isDone(); it.next())
			{
				if (length == segments.length)
				{
					segments = Arrays.copyOf(segments, length * 2);
				}

				final int type = it.currentSegment(coords);
				double x = 0, y = 0;
				if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO)
				{
					x = coords[0] + tx;
					y = coords[1] + ty;
				}
				else if (type != PathIterator.SEG_CLOSE)
				{
					return false;
				}

				segments[length] = type;
				segments[length + 1] = x;
				segments[length + 2] = y;
				length += SEGMENT_SIZE;
				hash = (hash * 31 + Double.doubleToRawLongBits(x)) * 31 + Double.doubleToRawLongBits(y);
			}

			this.length = length;
			this.windingRule = it.getWindingRule();
			this.stroke = stroke;
			// the upper bits of a double are the ones which differ between whole numbers
			this.hash = Long.hashCode(hash * 0x9e3779b97f4a7c15L);
			return true;
		}

		/**
		 * @param center whether to move points to the center of their pixel
		 * @return a path which is only valid until the next call
		 */
		private Path2D.Double toPath(boolean center)
		{
			path.reset();
			path.setWindingRule(windingRule);
			for (int i = 0; i < length; i += SEGMENT_SIZE)
			{
				if (segments[i] == PathIterator.SEG_CLOSE)
				{
					path.closePath();
					continue;
				}

				double x = segments[i + 1], y = segments[i + 2];
				if (center)
				{
					x = Math.floor(x) + .5;
					y = Math.floor(y) + .5;
				}
				if (segments[i] == PathIterator.SEG_MOVETO)
				{
					path.moveTo(x, y);
				}
				else
				{
					path.lineTo(x, y);
				}
			}
			return path;
		}

		@Override
		public int hashCode()
		{
			return hash;
		}

		@Override
		public boolean equals(Object o)
		{
			return o instanceof Outline
				&& hash == ((Outline) o).hash
				&& windingRule == ((Outline) o).windingRule
				&& Arrays.equals(segments, 0, length, ((Outline) o).segments, 0, ((Outline) o).length)
				&& stroke.equals(((Outline) o).stroke);
		}
	}

	private static final class CachedShape
	{
		private int draws;
		private final Rectangle bounds = new Rectangle();
		private PixelCoverage outline, inside; // null until they are computed, or if the shape is too large to keep

		/**
		 * Draw the shape in {@link #key}
		 *
		 * @return false if the coverage is neither kept nor loaded
		 */
		private boolean compute()
		{
			final boolean keep = ++draws >= MIN_DRAWS;
			if (!SAME_AS_JAVA)
			{
				if (keep)
				{
					computeWithJava();
				}
				return outline != null;
			}

			if (!loadCoverage())
			{
				return false;
			}

			ShapeRasterizer.outline.getBounds(bounds);
			ShapeRasterizer.inside.addTo(bounds);
			if (keep && bounds.width <= MAX_SIZE && bounds.height <= MAX_SIZE)
			{
				inside = keep(ShapeRasterizer.inside.getCoverage());
				outline = keep(ShapeRasterizer.outline.getCoverage());
				cacheSize += getSize();
			}
			return true;
		}

		private void clear()
		{
			if (outline != null)
			{
				cacheSize -= getSize();
				recycle(outline);
				recycle(inside);
			}
			draws = 0;
			outline = inside = null;
		}

		/**
		 * @return in bytes
		 */
		private int getSize()
		{
			return outline == null ? 0 : outline.getSize() + inside.getSize();
		}

		private void computeWithJava()
		{
			bounds.setBounds(key.toPath(false).getBounds());
			if (bounds.width > MAX_SIZE || bounds.height > MAX_SIZE)
			{
				return;
			}

			// The stroke can extend further than its width at sharp corners
			bounds.add(createStrokedShape().getBounds());
			bounds.grow(2, 2);
			final int right = bounds.x + bounds.width, bottom = bounds.y + bounds.height;
			if (bounds.width > MAX_SIZE || bounds.height > MAX_SIZE
				|| bounds.x < 0 || bounds.y < 0 || right > MAX_POSITION || bottom > MAX_POSITION)
			{
				return;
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
			graphics.draw(key.toPath(false));
			final PixelCoverage outline = PixelCoverage.take(scratch, bounds);
			graphics.fill(path);
			inside = PixelCoverage.take(scratch, bounds);
			graphics.dispose();
			this.outline = outline;
			cacheSize += getSize();
		}
	}
}
