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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.CompositeContext;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.Paint;
import java.awt.PaintContext;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.Transparency;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.ColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.DataBufferInt;
import java.awt.image.DirectColorModel;
import java.awt.image.Raster;
import java.awt.image.SinglePixelPackedSampleModel;
import java.awt.image.WritableRaster;
import java.util.Arrays;

/**
 * Draws the fill and borders of a {@link BackgroundComponent} by blending straight into the pixels of the
 * destination image, instead of through three passes of the Java2D antialiasing rasterizer.
 *
 * <p>Java2D hands a custom {@link Composite} a view of the destination pixels which is already clipped, so no
 * access to the image itself is needed. The blending rounds the same way as the Java2D loops, and gives the
 * same pixels.
 */
final class BackgroundRasterizer implements Paint, PaintContext, Composite, CompositeContext
{
	/**
	 * Backgrounds smaller than this have degenerate borders
	 */
	private static final int MIN_SIZE = 4;

	private final Color fill, outside, inside;
	// background bounds, in device space
	private final int x1, y1, x2, y2;

	private ColorModel colorModel;
	private int tileX, tileY;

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
			|| graphics.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL) == RenderingHints.VALUE_STROKE_PURE
			|| !AlphaComposite.SrcOver.equals(graphics.getComposite())
			|| !isPlainStroke(graphics.getStroke())
			|| !isSupported(graphics.getDeviceConfiguration()))
		{
			return false;
		}

		final AffineTransform transform = graphics.getTransform();
		final int tx = (int) transform.getTranslateX();
		final int ty = (int) transform.getTranslateY();
		if ((transform.getType() & ~AffineTransform.TYPE_TRANSLATION) != 0
			|| tx != transform.getTranslateX()
			|| ty != transform.getTranslateY())
		{
			return false;
		}

		final BackgroundRasterizer rasterizer = new BackgroundRasterizer(fill, outside, inside,
			rectangle.x + tx, rectangle.y + ty, rectangle.width, rectangle.height);
		final Object antialiasing = graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		final Composite composite = graphics.getComposite();

		// The edges are all on pixel boundaries, so antialiasing would have no effect
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		graphics.setComposite(rasterizer);
		graphics.setPaint(rasterizer);
		try
		{
			graphics.fillRect(rectangle.x, rectangle.y, rectangle.width, rectangle.height);
		}
		finally
		{
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
			graphics.setComposite(composite);
			graphics.setPaint(inside);
		}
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

	/**
	 * Only images with 8 bit color channels packed in an int are supported, which are either opaque or
	 * premultiplied by alpha. Blending is the same operation for both.
	 */
	private static boolean isSupported(GraphicsConfiguration configuration)
	{
		if (configuration == null || configuration.getDevice().getType() != GraphicsDevice.TYPE_IMAGE_BUFFER)
		{
			return false;
		}

		final ColorModel colorModel = configuration.getColorModel();
		if (!(colorModel instanceof DirectColorModel)
			|| colorModel.getTransferType() != DataBuffer.TYPE_INT
			|| !colorModel.getColorSpace().isCS_sRGB()
			|| colorModel.hasAlpha() && !colorModel.isAlphaPremultiplied())
		{
			return false;
		}

		final DirectColorModel directColorModel = (DirectColorModel) colorModel;
		return directColorModel.getRedMask() == 0xff0000
			&& directColorModel.getGreenMask() == 0xff00
			&& directColorModel.getBlueMask() == 0xff
			&& (!colorModel.hasAlpha() || directColorModel.getAlphaMask() == 0xff000000);
	}

	@Override
	public PaintContext createContext(ColorModel cm, Rectangle deviceBounds, Rectangle2D userBounds, AffineTransform xform, RenderingHints hints)
	{
		colorModel = cm;
		return this;
	}

	@Override
	public CompositeContext createContext(ColorModel srcColorModel, ColorModel dstColorModel, RenderingHints hints)
	{
		return this;
	}

	@Override
	public ColorModel getColorModel()
	{
		return colorModel;
	}

	@Override
	public int getTransparency()
	{
		return Transparency.TRANSLUCENT;
	}

	/**
	 * Called before each {@link #compose(Raster, Raster, WritableRaster)}, with the area it is going to be for
	 */
	@Override
	public Raster getRaster(int x, int y, int w, int h)
	{
		tileX = x;
		tileY = y;
		return null; // only passed on to compose, which doesn't need it
	}

	@Override
	public void compose(Raster src, Raster dstIn, WritableRaster dstOut)
	{
		final SinglePixelPackedSampleModel sampleModel = (SinglePixelPackedSampleModel) dstOut.getSampleModel();
		final DataBufferInt buffer = (DataBufferInt) dstOut.getDataBuffer();
		final int[] pixels = buffer.getData();
		final int stride = sampleModel.getScanlineStride();
		// index of the pixel at 0, 0 in device space
		final int origin = buffer.getOffset()
			+ sampleModel.getOffset(-dstOut.getSampleModelTranslateX(), -dstOut.getSampleModelTranslateY())
			- tileY * stride - tileX;
		final int mask = colorModel.hasAlpha() ? -1 : 0xffffff;
		final Rectangle clip = new Rectangle(tileX, tileY, dstOut.getWidth(), dstOut.getHeight());

		if (fill != null)
		{
			blend(pixels, origin, stride, clip, x1, y1, x2, y2, fill, mask);
		}
		blendBorder(pixels, origin, stride, clip, x1, y1, x2, y2, outside, mask);
		blendBorder(pixels, origin, stride, clip, x1 + 1, y1 + 1, x2 - 1, y2 - 1, inside, mask);
	}

	private static void blendBorder(int[] pixels, int origin, int stride, Rectangle clip, int x1, int y1, int x2, int y2, Color color, int mask)
	{
		blend(pixels, origin, stride, clip, x1, y1, x2, y1 + 1, color, mask);
		blend(pixels, origin, stride, clip, x1, y2 - 1, x2, y2, color, mask);
		blend(pixels, origin, stride, clip, x1, y1 + 1, x1 + 1, y2 - 1, color, mask);
		blend(pixels, origin, stride, clip, x2 - 1, y1 + 1, x2, y2 - 1, color, mask);
	}

	private static void blend(int[] pixels, int origin, int stride, Rectangle clip, int x1, int y1, int x2, int y2, Color color, int mask)
	{
		x1 = Math.max(x1, clip.x);
		y1 = Math.max(y1, clip.y);
		x2 = Math.min(x2, clip.x + clip.width);
		y2 = Math.min(y2, clip.y + clip.height);
		if (x1 >= x2)
		{
			return;
		}

		final int alpha = color.getAlpha();
		final int src = (alpha << 24
			| multiply(color.getRed(), alpha) << 16
			| multiply(color.getGreen(), alpha) << 8
			| multiply(color.getBlue(), alpha)) & mask;
		for (int y = y1; y < y2; ++y)
		{
			final int from = origin + y * stride + x1;
			final int to = from + x2 - x1;
			// Overlays are mostly drawn on parts of the interface which are still empty, so look for rows
			// which are a single color. Rows which aren't usually differ within the first few pixels.
			if (Arrays.equals(pixels, from, to - 1, pixels, from + 1, to))
			{
				blendRow(pixels, from, from + 1, src, 255 - alpha, mask);
				Arrays.fill(pixels, from + 1, to, pixels[from]);
			}
			else
			{
				blendRow(pixels, from, to, src, 255 - alpha, mask);
			}
		}
	}

	/**
	 * pixel = src + pixel * dstAlpha / 255, for two channels at a time. This is written so the JIT vectorizes it.
	 */
	private static void blendRow(int[] pixels, int from, int to, int src, int dstAlpha, int mask)
	{
		for (int i = from; i < to; ++i)
		{
			final int pixel = pixels[i];
			int rb = (pixel & 0xff00ff) * dstAlpha + 0x800080;
			rb = (rb + (rb >>> 8 & 0xff00ff)) >>> 8 & 0xff00ff;
			int ag = (pixel >>> 8 & 0xff00ff) * dstAlpha + 0x800080;
			ag = ag + (ag >>> 8 & 0xff00ff) & 0xff00ff00;
			pixels[i] = src + (rb | ag) & mask;
		}
	}

	/**
	 * a * b / 255, rounded to nearest
	 */
	private static int multiply(int a, int b)
	{
		final int t = a * b + 128;
		return t + (t >> 8) >> 8;
	}

	@Override
	public void dispose()
	{
	}
}
