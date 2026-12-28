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

import java.awt.AlphaComposite;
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
import java.awt.Shape;
import java.awt.Transparency;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.DataBufferInt;
import java.awt.image.DirectColorModel;
import java.awt.image.Raster;
import java.awt.image.SinglePixelPackedSampleModel;
import java.awt.image.WritableRaster;
import java.lang.ref.WeakReference;
import java.util.Arrays;

/**
 * Blends colors straight into the pixels of the image a {@link Graphics2D} draws to.
 *
 * <p>Java2D hands a custom {@link Composite} a view of the destination pixels which is already clipped, so no
 * access to the image itself is needed. The blending rounds the same way as the Java2D loops do, and gives the
 * same pixels.
 *
 * <p>Setting that up takes Java2D longer than blending a small shape, and creates garbage. A graphics always draws to
 * the same image, so the pixels are remembered for the graphics which was used last. As long as its clip is a
 * rectangle, the next shapes are blended without Java2D.
 */
public abstract class PixelRasterizer implements Paint, PaintContext, Composite, CompositeContext
{
	private static final int MIN_SOLID_LENGTH = 8;
	private static final Class<?> GRAPHICS_CLASS =
		new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics().getClass();

	private static volatile Target lastTarget;

	private ColorModel colorModel;
	private int tileX, tileY;

	private int[] pixels;
	private int origin; // index of the pixel at 0, 0 in device space
	private int stride;
	private int mask;
	private int clipX1, clipY1, clipX2, clipY2;
	private Graphics2D drawingTo; // while its pixels are not known yet

	/**
	 * Check whether drawing to the graphics is plain blending of colors into pixels, on whole pixel coordinates
	 */
	protected static boolean isSupported(Graphics2D graphics)
	{
		if (!AlphaComposite.SrcOver.equals(graphics.getComposite())
			|| graphics.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL) == RenderingHints.VALUE_STROKE_PURE
			|| !isSupported(graphics.getDeviceConfiguration()))
		{
			return false;
		}

		final AffineTransform transform = graphics.getTransform();
		return (transform.getType() & ~AffineTransform.TYPE_TRANSLATION) == 0
			&& transform.getTranslateX() == (int) transform.getTranslateX()
			&& transform.getTranslateY() == (int) transform.getTranslateY();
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

	/**
	 * Have {@link #rasterize()} called for the parts of a rectangle, in user space, which are not clipped
	 */
	protected final void draw(Graphics2D graphics, int x, int y, int width, int height)
	{
		final Target target = lastTarget;
		if (target != null && target.graphics.get() == graphics && drawTo(target, graphics, x, y, width, height))
		{
			return;
		}

		drawingTo = graphics.getClass() == GRAPHICS_CLASS ? graphics : null;
		final Object antialiasing = graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		final Composite composite = graphics.getComposite();
		final Paint paint = graphics.getPaint();

		// The rectangle is on pixel boundaries, so antialiasing would have no effect
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		graphics.setComposite(this);
		graphics.setPaint(this);
		try
		{
			graphics.fillRect(x, y, width, height);
		}
		finally
		{
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
			graphics.setComposite(composite);
			graphics.setPaint(paint);
			pixels = null;
			drawingTo = null;
		}
	}

	/**
	 * @return false if nothing was drawn, because this can't tell which pixels are clipped
	 */
	private boolean drawTo(Target target, Graphics2D graphics, int x, int y, int width, int height)
	{
		final int[] pixels = target.pixels.get();
		final Shape clip = graphics.getClip();
		if (pixels == null || clip != null && clip.getClass() != Rectangle.class)
		{
			return false;
		}

		final AffineTransform transform = graphics.getTransform();
		final int tx = (int) transform.getTranslateX();
		final int ty = (int) transform.getTranslateY();
		int x1 = Math.max(x + tx, 0);
		int y1 = Math.max(y + ty, 0);
		int x2 = Math.min(x + tx + width, target.width);
		int y2 = Math.min(y + ty + height, target.height);
		if (clip != null)
		{
			final Rectangle rectangle = (Rectangle) clip;
			x1 = (int) Math.max(x1, Math.min(x2, (long) rectangle.x + tx));
			y1 = (int) Math.max(y1, Math.min(y2, (long) rectangle.y + ty));
			// a clip can be as large as an int, so its other end may not fit in one
			x2 = (int) Math.max(0, Math.min(x2, (long) rectangle.x + tx + rectangle.width));
			y2 = (int) Math.max(0, Math.min(y2, (long) rectangle.y + ty + rectangle.height));
		}
		if (x1 >= x2 || y1 >= y2)
		{
			return true;
		}

		this.pixels = pixels;
		origin = target.origin;
		stride = target.stride;
		mask = target.mask;
		clipX1 = x1;
		clipY1 = y1;
		clipX2 = x2;
		clipY2 = y2;
		try
		{
			rasterize();
		}
		finally
		{
			this.pixels = null;
		}
		return true;
	}

	/**
	 * Draw using the blend methods, which take coordinates in device space and clip them
	 */
	protected abstract void rasterize();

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
	public final void compose(Raster src, Raster dstIn, WritableRaster dstOut)
	{
		final SinglePixelPackedSampleModel sampleModel = (SinglePixelPackedSampleModel) dstOut.getSampleModel();
		final DataBufferInt buffer = (DataBufferInt) dstOut.getDataBuffer();
		pixels = buffer.getData();
		stride = sampleModel.getScanlineStride();
		origin = buffer.getOffset()
			+ sampleModel.getOffset(-dstOut.getSampleModelTranslateX(), -dstOut.getSampleModelTranslateY())
			- tileY * stride - tileX;
		mask = colorModel.hasAlpha() ? -1 : 0xffffff;
		clipX1 = tileX;
		clipY1 = tileY;
		clipX2 = tileX + dstOut.getWidth();
		clipY2 = tileY + dstOut.getHeight();

		final Raster image = dstOut.getParent();
		if (drawingTo != null && image != null)
		{
			lastTarget = new Target(drawingTo, pixels, origin, stride, mask, image.getWidth(), image.getHeight());
			drawingTo = null;
		}
		rasterize();
	}

	/**
	 * Blend a color into a rectangle
	 */
	protected final void blend(int x1, int y1, int x2, int y2, Color color)
	{
		y1 = Math.max(y1, clipY1);
		y2 = Math.min(y2, clipY2);
		final int src = premultiply(color);
		for (int y = y1; y < y2; ++y)
		{
			blendSolid(x1, x2, y, src);
		}
	}

	/**
	 * Blend a premultiplied color into part of a row
	 */
	protected final void blendSolid(int x1, int x2, int y, int src)
	{
		x1 = Math.max(x1, clipX1);
		x2 = Math.min(x2, clipX2);
		if (x1 >= x2 || y < clipY1 || y >= clipY2)
		{
			return;
		}

		final int from = origin + y * stride + x1;
		blendRun(pixels, from, from + x2 - x1, src, mask);
	}

	/**
	 * Check whether nothing in a rectangle, in device space, is clipped
	 */
	final boolean isInside(int x1, int y1, int x2, int y2)
	{
		return x1 >= clipX1 && y1 >= clipY1 && x2 <= clipX2 && y2 <= clipY2;
	}

	/**
	 * @return the difference between the index of a pixel and of the one below it
	 */
	final int getStride()
	{
		return stride;
	}

	/**
	 * Blend a premultiplied color into pixels which are not clipped
	 *
	 * @param offsets index of each pixel, relative to the one at x, y
	 */
	final void blendPixels(int[] offsets, int from, int to, int x, int y, int src)
	{
		final int[] pixels = this.pixels;
		final int start = origin + y * stride + x;
		if (src >>> 24 == 255)
		{
			final int color = src & mask;
			for (int i = from; i < to; ++i)
			{
				pixels[start + offsets[i]] = color;
			}
			return;
		}

		for (int i = from; i < to; ++i)
		{
			blendPixel(pixels, start + offsets[i], src, mask);
		}
	}

	static void blendPixel(int[] pixels, int i, int src, int mask)
	{
		final int pixel = pixels[i];
		pixels[i] = src + scale(pixel, 255 - (src >>> 24)) & mask;
	}

	/**
	 * Blend a premultiplied color into consecutive pixels
	 */
	static void blendRun(int[] pixels, int from, int to, int src, int mask)
	{
		final int dstAlpha = 255 - (src >>> 24);
		if (from + 1 == to)
		{
			// most runs at the edges of a shape are a single pixel, which isn't worth a vectorized loop
			blendPixel(pixels, from, src, mask);
			return;
		}
		if (dstAlpha == 0)
		{
			Arrays.fill(pixels, from, to, src & mask);
			return;
		}

		// Overlays are mostly drawn on parts of the interface which are still empty, so look for rows
		// which are a single color. Rows which aren't usually differ within the first few pixels.
		if (to - from >= MIN_SOLID_LENGTH && Arrays.equals(pixels, from, to - 1, pixels, from + 1, to))
		{
			blendRow(pixels, from, from + 1, src & mask, dstAlpha, mask);
			Arrays.fill(pixels, from + 1, to, pixels[from]);
		}
		else
		{
			blendRow(pixels, from, to, src & mask, dstAlpha, mask);
		}
	}

	/**
	 * Blend shapes without storing their coverage first
	 *
	 * @return false if nothing was drawn, because the shape is partially clipped
	 */
	protected final boolean blend(ShapeCoverage shape, int[] colors)
	{
		if (!shape.isInside(clipX1, clipY1, clipX2, clipY2))
		{
			return false;
		}
		shape.blend(pixels, origin, stride, mask, colors);
		return true;
	}

	/**
	 * Blend a premultiplied color into part of a row, with a coverage from 0 to 255 for each pixel
	 */
	protected final void blendCoverage(int x1, int x2, int y, int src, byte[] coverage, int offset)
	{
		if (y < clipY1 || y >= clipY2)
		{
			return;
		}

		final int row = origin + y * stride;
		final int end = Math.min(x2, clipX2);
		for (int x = Math.max(x1, clipX1); x < end; ++x)
		{
			final int c = scale(src, coverage[offset + x - x1] & 0xff);
			final int pixel = pixels[row + x];
			pixels[row + x] = (pixel == 0 ? c : c + scale(pixel, 255 - (c >>> 24))) & mask;
		}
	}

	protected static int premultiply(Color color)
	{
		return scale(color.getRGB() | 0xff000000, color.getAlpha());
	}

	/**
	 * pixel = src + pixel * dstAlpha / 255. This is written so the JIT vectorizes it.
	 */
	private static void blendRow(int[] pixels, int from, int to, int src, int dstAlpha, int mask)
	{
		for (int i = from; i < to; ++i)
		{
			pixels[i] = src + scale(pixels[i], dstAlpha) & mask;
		}
	}

	/**
	 * Multiply all four channels of a color by alpha / 255, rounded to nearest
	 */
	protected static int scale(int color, int alpha)
	{
		int rb = (color & 0xff00ff) * alpha + 0x800080;
		rb = (rb + (rb >>> 8 & 0xff00ff)) >>> 8 & 0xff00ff;
		int ag = (color >>> 8 & 0xff00ff) * alpha + 0x800080;
		ag = ag + (ag >>> 8 & 0xff00ff) & 0xff00ff00;
		return rb | ag;
	}

	@Override
	public void dispose()
	{
	}

	/**
	 * The pixels a graphics draws to. This doesn't keep the image or the graphics in memory.
	 */
	private static final class Target
	{
		private final WeakReference<Graphics2D> graphics;
		private final WeakReference<int[]> pixels;
		private final int origin, stride, mask;
		private final int width, height;

		private Target(Graphics2D graphics, int[] pixels, int origin, int stride, int mask, int width, int height)
		{
			this.graphics = new WeakReference<>(graphics);
			this.pixels = new WeakReference<>(pixels);
			this.origin = origin;
			this.stride = stride;
			this.mask = mask;
			this.width = width;
			this.height = height;
		}
	}
}
