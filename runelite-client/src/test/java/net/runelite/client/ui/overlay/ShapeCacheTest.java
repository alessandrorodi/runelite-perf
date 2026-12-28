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
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RectangularShape;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Random;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import org.junit.Test;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

public class ShapeCacheTest
{
	private static final int SIZE = 160;

	/**
	 * Draw random shapes a few times each, which has to give the same pixels as Java2D every time
	 */
	@Test
	public void testSamePixelsAsJava2D()
	{
		for (int type : new int[]{BufferedImage.TYPE_INT_ARGB_PRE, BufferedImage.TYPE_INT_RGB, BufferedImage.TYPE_INT_ARGB})
		{
			final Random random = new Random(type);
			final ShapeCache cache = new ShapeCache();
			final BufferedImage expected = new BufferedImage(SIZE, SIZE, type);
			final BufferedImage actual = new BufferedImage(SIZE, SIZE, type);
			for (int i = 0; i < 1500; ++i)
			{
				// some are cut off by the edges
				final int x = random.nextInt(120) - 10;
				final int y = random.nextInt(120) - 10;
				final int size = 1 + random.nextInt(60);
				final RectangularShape shape = random.nextBoolean()
					? new Ellipse2D.Double(x, y, size, size)
					: new Arc2D.Double(x, y, size, size, 90, -random.nextInt(random.nextInt(4) == 0 ? 100 : 3600) / 10., Arc2D.OPEN);
				final boolean fill = random.nextInt(3) == 0;
				final boolean pure = random.nextBoolean();
				final BasicStroke stroke = new BasicStroke(1 + random.nextInt(6), BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL);
				final int translate = random.nextInt(8);

				for (int j = 0; j < 3; ++j)
				{
					final Color color = new Color(random.nextInt(), random.nextBoolean());
					final Graphics2D a = graphics(expected, pure, stroke, translate, color);
					final Graphics2D b = graphics(actual, pure, stroke, translate, color);
					if (fill)
					{
						a.fill(shape);
						cache.fill(b, shape);
					}
					else
					{
						a.draw(shape);
						cache.draw(b, shape);
					}
					assertEquals(a.getRenderingHints(), b.getRenderingHints());
					assertEquals(a.getComposite(), b.getComposite());
					assertEquals(a.getPaint(), b.getPaint());
					a.dispose();
					b.dispose();
					assertArrayEquals("shape " + i + " draw " + j, pixels(expected), pixels(actual));
				}
			}
		}
	}

	/**
	 * Globes are close to the top of the screen by default, and have to be kept there too
	 */
	@Test
	public void testShapesNextToTheEdgeAreKept()
	{
		final ShapeCache cache = new ShapeCache();
		final BasicStroke stroke = new BasicStroke(5, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL);
		final Ellipse2D.Double shape = new Ellipse2D.Double(4, 4, 40, 40);
		final Graphics2D graphics = spy(graphics(new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB_PRE), true, stroke, 0, Color.RED));
		for (int i = 0; i < 5; ++i)
		{
			cache.draw(graphics, shape);
		}
		verify(graphics, times(1)).draw(shape);
	}

	/**
	 * The lines of a closed arc can go further than its bounds
	 */
	@Test
	public void testClosedArcsAreLeftToJava2D()
	{
		final ShapeCache cache = new ShapeCache();
		final Arc2D.Double shape = new Arc2D.Double(40, 40, 7, 1, 90, -3, Arc2D.CHORD);
		final Graphics2D graphics = spy(graphics(new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB_PRE), false, new BasicStroke(2), 0, Color.RED));
		for (int i = 0; i < 5; ++i)
		{
			cache.draw(graphics, shape);
		}
		verify(graphics, times(5)).draw(shape);
	}

	/**
	 * A shape which changes after it was drawn is another shape
	 */
	@Test
	public void testShapeIsCopied()
	{
		final ShapeCache cache = new ShapeCache();
		final Ellipse2D.Double shape = new Ellipse2D.Double(20, 20, 40, 40);
		final BasicStroke stroke = new BasicStroke(2);
		for (int i = 0; i < 8; ++i)
		{
			shape.width = i / 4 % 2 == 0 ? 40 : 60;
			final BufferedImage expected = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB_PRE);
			final BufferedImage actual = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB_PRE);
			graphics(expected, false, stroke, 0, Color.RED).fill(shape);
			cache.fill(graphics(actual, false, stroke, 0, Color.RED), shape);
			assertArrayEquals(pixels(expected), pixels(actual));
		}
	}

	private static Graphics2D graphics(BufferedImage image, boolean pure, BasicStroke stroke, int translate, Color color)
	{
		final Graphics2D graphics = image.createGraphics();
		graphics.setClip(0, 0, SIZE, SIZE);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		if (pure)
		{
			graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		}
		graphics.setStroke(stroke);
		graphics.setColor(color);
		graphics.translate(translate, translate * 3);
		return graphics;
	}

	private static int[] pixels(BufferedImage image)
	{
		final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData().clone();
		if (image.getType() == BufferedImage.TYPE_INT_RGB)
		{
			// the upper bits are not used, and Java2D leaves different values there depending on the drawing loop
			for (int i = 0; i < pixels.length; ++i)
			{
				pixels[i] &= 0xffffff;
			}
		}
		return pixels;
	}
}
