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
package net.runelite.client.ui.overlay.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import net.runelite.client.ui.overlay.PixelRasterizer;

/**
 * Draws the fill and borders of a {@link BackgroundComponent} in one pass, instead of in three passes of the
 * Java2D antialiasing rasterizer.
 */
final class BackgroundRasterizer extends PixelRasterizer
{
	/**
	 * Backgrounds smaller than this have degenerate borders
	 */
	private static final int MIN_SIZE = 4;

	private final Color fill, outside, inside;
	// background bounds, in device space
	private final int x1, y1, x2, y2;

	private BackgroundRasterizer(Color fill, Color outside, Color inside, int x, int y, int width, int height)
	{
		this.fill = fill;
		this.outside = outside;
		this.inside = inside;
		this.x1 = x;
		this.y1 = y;
		this.x2 = x + width;
		this.y2 = y + height;
	}

	/**
	 * Draw a background, if it can be drawn with the exact same result as Java2D.
	 *
	 * @param fill color of the background, or null to only draw the borders
	 * @return false if nothing was drawn
	 */
	static boolean render(Graphics2D graphics, Rectangle rectangle, Color fill, Color outside, Color inside)
	{
		if (rectangle.width < MIN_SIZE || rectangle.height < MIN_SIZE
			|| !isSupported(graphics)
			|| !isPlainStroke(graphics.getStroke()))
		{
			return false;
		}

		final AffineTransform transform = graphics.getTransform();
		new BackgroundRasterizer(fill, outside, inside,
			rectangle.x + (int) transform.getTranslateX(), rectangle.y + (int) transform.getTranslateY(),
			rectangle.width, rectangle.height)
			.draw(graphics, rectangle.x, rectangle.y, rectangle.width, rectangle.height);
		graphics.setColor(inside);
		return true;
	}

	private static boolean isPlainStroke(Stroke stroke)
	{
		if (!(stroke instanceof BasicStroke))
		{
			return false;
		}

		final BasicStroke basicStroke = (BasicStroke) stroke;
		return basicStroke.getLineWidth() == 1f
			&& basicStroke.getLineJoin() == BasicStroke.JOIN_MITER
			&& basicStroke.getDashArray() == null;
	}

	@Override
	protected void rasterize()
	{
		if (fill != null)
		{
			blend(x1, y1, x2, y2, fill);
		}
		blendBorder(x1, y1, x2, y2, outside);
		blendBorder(x1 + 1, y1 + 1, x2 - 1, y2 - 1, inside);
	}

	private void blendBorder(int x1, int y1, int x2, int y2, Color color)
	{
		blend(x1, y1, x2, y1 + 1, color);
		blend(x1, y2 - 1, x2, y2, color);
		blend(x1, y1 + 1, x1 + 1, y2 - 1, color);
		blend(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}
}
