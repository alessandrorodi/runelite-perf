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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.runelite.api.geometry.RectangleUnion;
import net.runelite.api.model.Jarvis;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import org.junit.Test;

/**
 * Compares {@link OverlayUtil#renderPolygon} pixel by pixel to the same polygon drawn by Java2D
 */
public class OverlayUtilTest
{
	private static final int WIDTH = 200;
	private static final int HEIGHT = 160;
	private static final int[] IMAGE_TYPES = {
		BufferedImage.TYPE_INT_RGB,
		BufferedImage.TYPE_INT_ARGB_PRE,
		BufferedImage.TYPE_INT_ARGB,
	};
	private static final int ITERATIONS = Integer.getInteger("overlayTestIterations", 4000);

	private final Random random = new Random(Long.getLong("overlayTestSeed", 42));

	@Test
	public void testRandomPolygons()
	{
		for (int i = 0; i < ITERATIONS; ++i)
		{
			final Polygon polygon = random.nextInt(4) == 0 ? randomPolygon(3 + random.nextInt(6), 200) : randomTile();
			final Stroke stroke = random.nextInt(3) == 0 ? new BasicStroke(random.nextInt(40) / 8f) : new BasicStroke(2);
			final int tx = random.nextInt(60) - 30;
			final int ty = random.nextInt(60) - 30;
			final Shape clip = randomClip();
			assertSame(IMAGE_TYPES[i % IMAGE_TYPES.length], polygon, randomColor(), randomColor(), stroke, g ->
			{
				g.setClip(clip);
				g.translate(tx, ty);
			});
		}
	}

	private Shape randomClip()
	{
		switch (random.nextInt(10))
		{
			case 0:
				return new Ellipse2D.Float(10, 10, 170, 130);
			case 1:
			{
				// shapes are drawn in several parts, next to each other
				final Path2D.Float path = new Path2D.Float();
				path.append(new Rectangle(3, 5, 80, 145), false);
				path.append(new Rectangle(90, 5, 98, 145), false);
				return path;
			}
			case 2:
			{
				// or below each other
				final Path2D.Float path = new Path2D.Float();
				path.append(new Rectangle(3, 5, 185, 60), false);
				path.append(new Rectangle(3, 72, 185, 78), false);
				return path;
			}
			case 3:
				return new Rectangle2D.Double(3.4, 5.6, 170.3, 120.9);
			case 4:
				return new Rectangle(-10, -10, 500, 500);
			case 5:
				return new Rectangle(0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE);
			default:
				return new Rectangle(3, 5, 185, 145);
		}
	}

	/**
	 * Hulls, clickboxes and other shapes which are different in each frame
	 */
	@Test
	public void testRandomShapes()
	{
		for (int i = 0; i < ITERATIONS; ++i)
		{
			final Shape shape = randomShape(random.nextInt(5));
			final Stroke stroke = random.nextInt(3) == 0 ? new BasicStroke(random.nextInt(40) / 8f) : new BasicStroke(2);
			final int tx = random.nextInt(20) - 10;
			final int ty = random.nextInt(20) - 10;
			assertSame(IMAGE_TYPES[i % 2], shape, randomColor(), randomColor(), stroke, g ->
			{
				// without a clip everything is left to Java2D
				g.setClip(0, 0, WIDTH, HEIGHT);
				g.translate(tx, ty);
			});
		}
	}

	/**
	 * The other tests would also pass if every shape was left to Java2D
	 */
	@Test
	public void testShapesAreSupported()
	{
		assumeTrue(Arrays.asList("11", "17").contains(System.getProperty("java.specification.version")));
		final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB_PRE);
		final Graphics2D graphics = graphics(image, new int[0], g -> g.setClip(0, 0, WIDTH, HEIGHT));
		for (int i = 0; i < 50; ++i)
		{
			assertTrue(ShapeRasterizer.render(graphics, randomShape(i % 2), Color.CYAN, Color.BLUE, new BasicStroke(2)));
		}
		graphics.dispose();
	}

	private Shape randomShape(int kind)
	{
		switch (kind)
		{
			case 0: // hull
			{
				final int[] xs = new int[200];
				final int[] ys = new int[xs.length];
				final int width = 1 + random.nextInt(40);
				final int height = 1 + random.nextInt(40);
				for (int i = 0; i < xs.length; ++i)
				{
					xs[i] = (int) (100 + Math.max(-2, Math.min(2, random.nextGaussian())) * width);
					ys[i] = (int) (80 + Math.max(-2, Math.min(2, random.nextGaussian())) * height * .8);
				}
				return Jarvis.convexHull(xs, ys);
			}
			case 1: // clickbox
			{
				final List<RectangleUnion.Rectangle> rectangles = new ArrayList<>();
				for (int i = 1 + random.nextInt(12); i > 0; --i)
				{
					final int x = 20 + random.nextInt(100);
					final int y = 20 + random.nextInt(80);
					rectangles.add(new RectangleUnion.Rectangle(x, y, x + 5 + random.nextInt(40), y + 5 + random.nextInt(30)));
				}
				return RectangleUnion.union(rectangles);
			}
			case 2: // several parts, some of which overlap
			{
				final Path2D.Float path = new Path2D.Float(random.nextInt(2));
				for (int i = 0; i < 3; ++i)
				{
					path.append(randomTile(), false);
				}
				return path;
			}
			case 3: // not on whole pixels, and not closed
			{
				final Path2D.Double path = new Path2D.Double(random.nextInt(2));
				path.moveTo(20 + random.nextDouble() * 150, 20 + random.nextDouble() * 110);
				for (int i = 0; i < 5; ++i)
				{
					path.lineTo(20 + random.nextDouble() * 150, 20 + random.nextDouble() * 110);
				}
				return path;
			}
			default: // more edges per row than usual
				return randomPolygon(10 + random.nextInt(60), 150);
		}
	}

	@Test
	public void testUnusualGraphics()
	{
		final Color color = new Color(255, 200, 0, 200);
		final Color fill = new Color(0, 0, 0, 50);
		final Stroke stroke = new BasicStroke(2);
		for (int type : IMAGE_TYPES)
		{
			final Polygon polygon = randomTile();
			assertSame(type, polygon, color, null, stroke, g ->
			{
			});
			assertSame(type, polygon, color, fill, stroke, g -> g.scale(1.25, 1.25));
			assertSame(type, polygon, color, fill, stroke, g -> g.rotate(.2));
			assertSame(type, polygon, color, fill, stroke, g -> g.translate(.5, .25));
			assertSame(type, polygon, color, fill, stroke, g -> g.setComposite(AlphaComposite.SrcOver.derive(.5f)));
			assertSame(type, polygon, color, fill, stroke, g -> g.setComposite(AlphaComposite.Src));
			assertSame(type, polygon, color, fill, stroke, g -> g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE));
			assertSame(type, polygon, color, fill, stroke, g -> g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF));
			assertSame(type, polygon, color, fill, new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND), g ->
			{
			});
			assertSame(type, polygon, color, fill, new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{4, 3}, 1), g ->
			{
			});
			assertSame(type, new Polygon(), color, fill, stroke, g ->
			{
			});
			assertSame(type, new Polygon(new int[]{0, 9000, 40}, new int[]{0, 40, 7000}, 3), color, fill, stroke, g ->
			{
			});
			assertSame(type, new Path2D.Double(), color, fill, stroke, g ->
			{
			});
			assertSame(type, new Line2D.Float(10, 20, 50, 30), color, fill, stroke, g ->
			{
			});
			assertSame(type, new Ellipse2D.Float(10, 20, 50, 30), color, fill, stroke, g ->
			{
			});
			assertSame(type, new Rectangle(10, 20, 50, 30), color, fill, stroke, g ->
			{
			});
		}
	}

	private void assertSame(int type, Shape shape, Color color, Color fill, Stroke stroke, Consumer<Graphics2D> setup)
	{
		final int[] background = randomPixels(type);
		final BufferedImage expected = new BufferedImage(WIDTH, HEIGHT, type);
		final Graphics2D expectedGraphics = graphics(expected, background, setup);
		final Stroke originalStroke = expectedGraphics.getStroke();
		expectedGraphics.setColor(color);
		expectedGraphics.setStroke(stroke);
		expectedGraphics.draw(shape);
		expectedGraphics.setColor(fill);
		expectedGraphics.fill(shape);
		expectedGraphics.setStroke(originalStroke);

		// The coverage of a shape is kept from the second time on, or from the fourth time if it is taken from Java2D
		for (int i = 0; i < 6; ++i)
		{
			final BufferedImage actual = new BufferedImage(WIDTH, HEIGHT, type);
			// PixelRasterizer takes another path for a graphics which was used before
			final Graphics2D actualGraphics = i % 2 == 0
				? graphics(actual, background, setup)
				: usedGraphics(actual, background, setup);
			OverlayUtil.renderPolygon(actualGraphics, shape, color, fill, stroke);

			assertArrayEquals("time " + i + " type " + type + " " + shape, colors(expected), colors(actual));
			assertEquals(expectedGraphics.getRenderingHints(), actualGraphics.getRenderingHints());
			assertEquals(expectedGraphics.getComposite(), actualGraphics.getComposite());
			assertEquals(expectedGraphics.getPaint(), actualGraphics.getPaint());
			assertEquals(expectedGraphics.getStroke(), actualGraphics.getStroke());
			actualGraphics.dispose();
		}
		expectedGraphics.dispose();
	}

	private static Graphics2D graphics(BufferedImage image, int[] background, Consumer<Graphics2D> setup)
	{
		System.arraycopy(background, 0, pixels(image), 0, background.length);
		final Graphics2D graphics = image.createGraphics();
		OverlayUtil.setGraphicProperties(graphics);
		setup.accept(graphics);
		return graphics;
	}

	private static Graphics2D usedGraphics(BufferedImage image, int[] background, Consumer<Graphics2D> setup)
	{
		final Graphics2D graphics = image.createGraphics();
		OverlayUtil.setGraphicProperties(graphics);
		drawTile(graphics, 30);
		graphics.setClip(null);
		graphics.setPaint(Color.WHITE);
		System.arraycopy(background, 0, pixels(image), 0, background.length);
		setup.accept(graphics);
		return graphics;
	}

	private static void drawTile(Graphics2D graphics, int x)
	{
		graphics.setClip(0, 0, WIDTH, HEIGHT);
		OverlayUtil.renderPolygon(graphics, new Polygon(new int[]{x, x + 30, x + 40, x + 10}, new int[]{20, 25, 45, 40}, 4),
			Color.CYAN, new Color(0, 0, 0, 50), new BasicStroke(2));
	}

	@Test
	public void testPartOfAnImage()
	{
		final int[][] results = new int[2][];
		for (int i = 0; i < results.length; ++i)
		{
			final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
			final BufferedImage part = image.getSubimage(17, 9, 60, 40);
			for (int x = 0; x < 60; x += 5)
			{
				// each draw is the first for its graphics, or only the first one is
				final Graphics2D graphics = part.createGraphics();
				OverlayUtil.setGraphicProperties(graphics);
				if (i == 0)
				{
					drawTile(graphics, x);
				}
				else
				{
					for (; x < 60; x += 5)
					{
						drawTile(graphics, x);
					}
				}
				graphics.dispose();
			}
			results[i] = colors(image);
		}
		assertArrayEquals(results[0], results[1]);
	}

	@Test
	public void testDisposedGraphics()
	{
		final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		final Graphics2D graphics = image.createGraphics();
		OverlayUtil.setGraphicProperties(graphics);
		drawTile(graphics, 30);
		final int[] expected = colors(image);
		graphics.dispose();
		drawTile(graphics, 80);
		assertArrayEquals(expected, colors(image));
	}

	/**
	 * The image of the game is large, and there is a new one each time the client is resized
	 */
	@Test
	public void testImageIsNotKept() throws InterruptedException
	{
		final WeakReference<BufferedImage> image = new WeakReference<>(drawToNewImage());
		for (int i = 0; i < 50 && image.get() != null; ++i)
		{
			System.gc();
			Thread.sleep(10);
		}
		assertNull(image.get());
	}

	private static BufferedImage drawToNewImage()
	{
		final BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		final Graphics2D graphics = image.createGraphics();
		OverlayUtil.setGraphicProperties(graphics);
		drawTile(graphics, 30);
		drawTile(graphics, 30);
		return image;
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
	 * Half of the rows are a single color, and some of those are empty
	 */
	private int[] randomPixels(int type)
	{
		final int[] pixels = new int[WIDTH * HEIGHT];
		for (int y = 0; y < HEIGHT; ++y)
		{
			final boolean solid = random.nextBoolean();
			final int color = random.nextBoolean() ? 0 : randomPixel(type);
			for (int x = 0; x < WIDTH; ++x)
			{
				pixels[y * WIDTH + x] = solid ? color : randomPixel(type);
			}
		}
		return pixels;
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
		return new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), random.nextInt(4) == 0 ? 255 : random.nextInt(256));
	}

	private Polygon randomPolygon(int points, int size)
	{
		final Polygon polygon = new Polygon();
		for (int i = 0; i < points; ++i)
		{
			polygon.addPoint(random.nextInt(size), random.nextInt(size));
		}
		return polygon;
	}

	private Polygon randomTile()
	{
		final int x = random.nextInt(WIDTH) - 20;
		final int y = random.nextInt(HEIGHT) - 20;
		final int w = 4 + random.nextInt(90);
		final int h = 3 + random.nextInt(50);
		final Polygon polygon = new Polygon();
		polygon.addPoint(x + random.nextInt(w), y);
		polygon.addPoint(x + w, y + random.nextInt(h));
		polygon.addPoint(x + random.nextInt(w), y + h);
		polygon.addPoint(x, y + random.nextInt(h));
		return polygon;
	}
}
