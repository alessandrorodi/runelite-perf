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
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.RectangularShape;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.Value;

/**
 * Draws antialiased circles and arcs which stay the same for many frames.
 *
 * <p>Java2D computes which pixels are covered by a shape each time it is drawn, and this takes most of the time.
 * Here the coverage is kept from the second time on, and only the color is blended. The pixels are the same.
 *
 * <p>Not thread safe.
 */
public final class ShapeCache
{
	private static final int MAX_ENTRIES = 64;
	private static final int MAX_SIZE = 512;
	private static final int MAX_POSITION = 4096;

	private final Map<Key, Entry> entries = new LinkedHashMap<>(16, .75f, true);
	/**
	 * Java2D draws shapes here at the position they have on the screen. It is as large as the shapes needed so far,
	 * and black between uses.
	 */
	private BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY);

	/**
	 * The same as {@link Graphics2D#fill}
	 */
	public void fill(Graphics2D graphics, RectangularShape shape)
	{
		if (!render(graphics, shape, null))
		{
			graphics.fill(shape);
		}
	}

	/**
	 * The same as {@link Graphics2D#draw}
	 */
	public void draw(Graphics2D graphics, RectangularShape shape)
	{
		if (!render(graphics, shape, graphics.getStroke()))
		{
			graphics.draw(shape);
		}
	}

	private boolean render(Graphics2D graphics, RectangularShape shape, @Nullable Stroke stroke)
	{
		if (graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING) != RenderingHints.VALUE_ANTIALIAS_ON
			|| !(graphics.getPaint() instanceof Color)
			|| stroke != null && stroke.getClass() != BasicStroke.class
			// Lines from the ends of a very short arc can reach further than the area that is kept
			|| shape instanceof Arc2D && ((Arc2D) shape).getArcType() != Arc2D.OPEN
			|| !CoverageRasterizer.isSupportedCoverage(graphics))
		{
			return false;
		}

		// The coverage is different at another position, so it is computed and kept for each
		final AffineTransform transform = graphics.getTransform();
		final int tx = (int) transform.getTranslateX();
		final int ty = (int) transform.getTranslateY();
		final Object strokeControl = graphics.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);

		Entry entry = entries.get(new Key(shape, stroke, strokeControl, tx, ty));
		if (entry == null)
		{
			// Shapes which change all the time are not worth the effort
			entries.put(new Key((RectangularShape) shape.clone(), stroke, strokeControl, tx, ty), new Entry());
			if (entries.size() > MAX_ENTRIES)
			{
				final Iterator<Entry> it = entries.values().iterator();
				it.next();
				it.remove();
			}
			return false;
		}

		if (!entry.computed)
		{
			entry.compute(this, shape, stroke, strokeControl, tx, ty);
		}

		if (entry.coverage == null)
		{
			return false;
		}

		// Java2D computes coverage slightly differently for shapes which are partially clipped
		final Rectangle bounds = new Rectangle(entry.bounds);
		bounds.translate(-tx, -ty);
		final Rectangle clip = graphics.getClipBounds();
		if (clip == null || !clip.contains(bounds))
		{
			return false;
		}

		new CoverageRasterizer(entry.coverage, graphics.getColor())
			.draw(graphics, bounds.x, bounds.y, bounds.width, bounds.height);
		return true;
	}

	private BufferedImage getScratch(int width, int height)
	{
		if (scratch.getWidth() < width || scratch.getHeight() < height)
		{
			// Allocating a large image can take longer than a frame, so neighboring shapes should not each grow it
			scratch = new BufferedImage(roundUp(Math.max(scratch.getWidth(), width)),
				roundUp(Math.max(scratch.getHeight(), height)), BufferedImage.TYPE_BYTE_GRAY);
		}
		return scratch;
	}

	private static int roundUp(int size)
	{
		return (size + 255) & ~255;
	}

	@Value
	private static class Key
	{
		RectangularShape shape;
		@Nullable
		Stroke stroke; // null to fill the shape
		Object strokeControl;
		int x;
		int y;
	}

	private static class Entry
	{
		private boolean computed;
		private Rectangle bounds;
		private PixelCoverage coverage; // null if the shape is not supported

		private void compute(ShapeCache cache, RectangularShape shape, @Nullable Stroke stroke, Object strokeControl, int x, int y)
		{
			computed = true;

			bounds = (stroke == null ? shape : stroke.createStrokedShape(shape)).getBounds();
			bounds.translate(x, y);
			// Java2D moves points to the center of a pixel before it applies the stroke. This can turn the ends of
			// a very short arc in any direction.
			final int margin = 2 + (stroke == null ? 0 : (int) Math.ceil(((BasicStroke) stroke).getLineWidth()));
			bounds.grow(margin, margin);
			final int right = bounds.x + bounds.width;
			final int bottom = bounds.y + bounds.height;
			if (bounds.width > MAX_SIZE || bounds.height > MAX_SIZE
				|| right <= 0 || bottom <= 0 || right > MAX_POSITION || bottom > MAX_POSITION)
			{
				return;
			}
			bounds = bounds.intersection(new Rectangle(right, bottom));

			final BufferedImage image = cache.getScratch(right, bottom);
			final Graphics2D graphics = image.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			if (strokeControl != null)
			{
				graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, strokeControl);
			}
			graphics.setColor(Color.WHITE);
			graphics.translate(x, y);
			if (stroke == null)
			{
				graphics.fill(shape);
			}
			else
			{
				graphics.setStroke(stroke);
				graphics.draw(shape);
			}
			graphics.dispose();
			final PixelCoverage coverage = PixelCoverage.take(image, bounds); // clears the image too

			// The margin is mostly empty. Without it, shapes close to the edge of the screen can be kept too.
			bounds = getCoveredBounds(coverage);
			if (bounds.x > 0 && bounds.y > 0) // otherwise a part may be missing
			{
				bounds.grow(1, 1);
				this.coverage = coverage;
			}
		}

		private static Rectangle getCoveredBounds(PixelCoverage coverage)
		{
			int x1 = Integer.MAX_VALUE, y1 = Integer.MAX_VALUE, x2 = 0, y2 = 0;
			final int[] runs = coverage.runs;
			for (int i = 0; i < coverage.runsLength; i += PixelCoverage.RUN_SIZE)
			{
				x1 = Math.min(x1, runs[i]);
				x2 = Math.max(x2, runs[i + 1]);
				y1 = Math.min(y1, runs[i + 2]);
				y2 = Math.max(y2, runs[i + 2] + 1);
			}
			return x1 < x2 ? new Rectangle(x1, y1, x2 - x1, y2 - y1) : new Rectangle(1, 1, 0, 0);
		}
	}

	@RequiredArgsConstructor
	private static class CoverageRasterizer extends PixelRasterizer
	{
		private final PixelCoverage coverage;
		private final Color color;

		/**
		 * Stroke control changes the coverage, but not how it is blended
		 */
		private static boolean isSupportedCoverage(Graphics2D graphics)
		{
			final Object strokeControl = graphics.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
			if (strokeControl != RenderingHints.VALUE_STROKE_PURE)
			{
				return isSupported(graphics);
			}

			graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_DEFAULT);
			try
			{
				return isSupported(graphics);
			}
			finally
			{
				graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, strokeControl);
			}
		}

		@Override
		protected void rasterize()
		{
			final int src = premultiply(color);
			final int[] runs = coverage.runs;
			for (int i = 0; i < coverage.runsLength; i += PixelCoverage.RUN_SIZE)
			{
				final int offset = runs[i + 3];
				if (offset == PixelCoverage.SOLID)
				{
					blendSolid(runs[i], runs[i + 1], runs[i + 2], src);
				}
				else
				{
					blendCoverage(runs[i], runs[i + 1], runs[i + 2], src, coverage.partial, offset);
				}
			}
		}
	}
}
