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
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.Random;
import java.util.function.Consumer;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Compares {@link BackgroundComponent} pixel by pixel to the same background drawn by Java2D
 */
public class BackgroundComponentTest
{
	private static final int WIDTH = 160;
	private static final int HEIGHT = 120;
	private static final int[] IMAGE_TYPES = {
		BufferedImage.TYPE_INT_RGB,
		BufferedImage.TYPE_INT_ARGB_PRE,
		BufferedImage.TYPE_INT_ARGB,
	};

	private final Random random = new Random(42);

	@Test
	public void testRandomBackgrounds()
	{
		for (int i = 0; i < 6000; ++i)
		{
			final int type = IMAGE_TYPES[i % IMAGE_TYPES.length];
			final Rectangle rectangle = new Rectangle(random.nextInt(200) - 40, random.nextInt(160) - 40, random.nextInt(140), random.nextInt(100));
			final int tx = random.nextInt(40) - 20;
			final int ty = random.nextInt(40) - 20;
			final Shape clip = random.nextInt(4) == 0 ? new Ellipse2D.Float(10, 10, 130, 100)
				: random.nextInt(4) == 0 ? new Rectangle2D.Double(3.4, 5.6, 140.3, 100.9)
				: random.nextInt(4) == 0 ? new Rectangle(random.nextInt(10), 0, Integer.MAX_VALUE, Integer.MAX_VALUE)
				: new Rectangle(3, 5, 150, 110);
			final boolean antialiasing = random.nextInt(4) != 0;
			assertSame(type, rectangle, randomColor(), random.nextBoolean(), g ->
			{
				g.setClip(clip);
				g.translate(tx, ty);
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					antialiasing ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF);
			});
		}
	}

	@Test
	public void testAllAlphas()
	{
		for (int alpha = 0; alpha < 256; ++alpha)
		{
			for (int type : IMAGE_TYPES)
			{
				assertSame(type, new Rectangle(2, 2, WIDTH - 4, HEIGHT - 4), new Color(70, 61, 50, alpha), true, g ->
				{
				});
			}
		}
	}

	@Test
	public void testUnusualGraphics()
	{
		for (int type : IMAGE_TYPES)
		{
			final Rectangle rectangle = new Rectangle(10, 10, 80, 50);
			final Color color = new Color(70, 61, 50, 156);
			assertSame(type, rectangle, color, true, g -> g.scale(1.25, 1.25));
			assertSame(type, rectangle, color, true, g -> g.rotate(.2));
			assertSame(type, rectangle, color, true, g -> g.translate(.5, .25));
			assertSame(type, rectangle, color, true, g -> g.setStroke(new BasicStroke(3)));
			assertSame(type, rectangle, color, true, g -> g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)));
			assertSame(type, rectangle, color, true, g -> g.setComposite(AlphaComposite.SrcOver.derive(.5f)));
			assertSame(type, rectangle, color, true, g -> g.setComposite(AlphaComposite.Src));
			assertSame(type, rectangle, color, true, g -> g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE));
		}
	}

	@Test
	public void testFastPathIsUsed()
	{
		final Rectangle rectangle = new Rectangle(10, 10, 80, 50);
		for (int type : new int[]{BufferedImage.TYPE_INT_RGB, BufferedImage.TYPE_INT_ARGB_PRE})
		{
			final Graphics2D graphics = new BufferedImage(WIDTH, HEIGHT, type).createGraphics();
			assertTrue(BackgroundRasterizer.render(graphics, rectangle, Color.RED, Color.GREEN, Color.BLUE));
		}
		final Graphics2D graphics = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB).createGraphics();
		assertFalse(BackgroundRasterizer.render(graphics, rectangle, Color.RED, Color.GREEN, Color.BLUE));
	}

	private void assertSame(int type, Rectangle rectangle, Color color, boolean fill, Consumer<Graphics2D> setup)
	{
		final BufferedImage expected = new BufferedImage(WIDTH, HEIGHT, type);
		final BufferedImage actual = new BufferedImage(WIDTH, HEIGHT, type);
		final Graphics2D expectedGraphics = expected.createGraphics();
		final Graphics2D actualGraphics = actual.createGraphics();
		if (random.nextBoolean())
		{
			// PixelRasterizer takes another path for a graphics which was used before
			new BackgroundComponent(Color.RED, new Rectangle(10, 10, 50, 30), true).render(actualGraphics);
			actualGraphics.setPaint(Color.WHITE);
		}

		final int[] pixels = pixels(actual);
		randomPixels(pixels, type);
		System.arraycopy(pixels, 0, pixels(expected), 0, pixels.length);

		for (Graphics2D g : Arrays.asList(expectedGraphics, actualGraphics))
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			setup.accept(g);
		}

		renderWithJava2D(expectedGraphics, rectangle, color, fill);
		final BackgroundComponent component = new BackgroundComponent(color, rectangle, fill);
		assertEquals(rectangle.getSize(), component.render(actualGraphics));

		assertArrayEquals(type + " " + rectangle + " " + color + " " + color.getAlpha(), colors(expected), colors(actual));
		assertEquals(expectedGraphics.getRenderingHints(), actualGraphics.getRenderingHints());
		assertEquals(expectedGraphics.getComposite(), actualGraphics.getComposite());
		assertEquals(expectedGraphics.getPaint(), actualGraphics.getPaint());
		expectedGraphics.dispose();
		actualGraphics.dispose();
	}

	private static void renderWithJava2D(Graphics2D graphics, Rectangle r, Color color, boolean fill)
	{
		if (fill)
		{
			graphics.setColor(color);
			graphics.fill(r);
		}
		graphics.setColor(new Color((int) (color.getRed() * .8f), (int) (color.getGreen() * .8f), (int) (color.getBlue() * .8f),
			Math.min(255, (int) (color.getAlpha() * 1.4f))));
		graphics.draw(new Rectangle(r.x, r.y, r.width - 1, r.height - 1));
		graphics.setColor(new Color(Math.min(255, (int) (color.getRed() * 1.2f)), Math.min(255, (int) (color.getGreen() * 1.2f)),
			Math.min(255, (int) (color.getBlue() * 1.2f)), Math.min(255, (int) (color.getAlpha() * 1.4f))));
		graphics.draw(new Rectangle(r.x + 1, r.y + 1, r.width - 3, r.height - 3));
	}

	private static int[] pixels(BufferedImage image)
	{
		return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
	}

	/**
	 * The upper 8 bits of TYPE_INT_RGB are padding, which Java2D sometimes sets
	 */
	private static int[] colors(BufferedImage image)
	{
		final int mask = image.getType() == BufferedImage.TYPE_INT_RGB ? 0xffffff : -1;
		return Arrays.stream(pixels(image)).map(p -> p & mask).toArray();
	}

	/**
	 * Half of the rows are a single color
	 */
	private void randomPixels(int[] pixels, int type)
	{
		for (int y = 0; y < HEIGHT; ++y)
		{
			final boolean solid = random.nextBoolean();
			final int color = randomPixel(type);
			for (int x = 0; x < WIDTH; ++x)
			{
				pixels[y * WIDTH + x] = solid ? color : randomPixel(type);
			}
		}
	}

	private int randomPixel(int type)
	{
		final int pixel = random.nextInt();
		if (type == BufferedImage.TYPE_INT_RGB)
		{
			return pixel & 0xffffff;
		}
		if (type == BufferedImage.TYPE_INT_ARGB)
		{
			return pixel;
		}
		final int alpha = pixel >>> 24;
		return alpha << 24
			| (pixel >> 16 & 0xff) * alpha / 255 << 16
			| (pixel >> 8 & 0xff) * alpha / 255 << 8
			| (pixel & 0xff) * alpha / 255;
	}

	private Color randomColor()
	{
		return new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), random.nextInt(256));
	}
}
