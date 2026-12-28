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
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.Random;
import java.util.function.Consumer;
import net.runelite.client.ui.FontManager;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

/**
 * Compares {@link TextRasterizer} pixel by pixel to the same text drawn by Java2D
 */
public class TextRasterizerTest
{
	private static final int WIDTH = 240;
	private static final int HEIGHT = 60;
	private static final int[] IMAGE_TYPES = {
		BufferedImage.TYPE_INT_RGB,
		BufferedImage.TYPE_INT_ARGB_PRE,
		BufferedImage.TYPE_INT_ARGB,
	};
	private static final Font[] FONTS = {
		FontManager.getRunescapeFont(),
		FontManager.getRunescapeSmallFont(),
		FontManager.getRunescapeBoldFont(),
		FontManager.getRunescapeFont().deriveFont(32f),
		new Font(Font.DIALOG, Font.PLAIN, 16),
		new Font(Font.SERIF, Font.BOLD | Font.ITALIC, 13),
		new Font(Font.MONOSPACED, Font.PLAIN, 11),
	};
	private static final int ITERATIONS = Integer.getInteger("overlayTestIterations", 10000);

	private final Random random = new Random(Long.getLong("overlayTestSeed", 42));

	@Before
	public void before()
	{
		Arrays.stream(FONTS).forEach(TextRasterizer::load);
	}

	@Test
	public void testRandomText()
	{
		for (int i = 0; i < ITERATIONS; ++i)
		{
			final Font font = FONTS[random.nextInt(FONTS.length)];
			final int tx = random.nextInt(40) - 20;
			final int ty = random.nextInt(40) - 20;
			final Object antialiasing = random.nextInt(4) == 0 ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON;
			final Shape clip = random.nextInt(8) == 0
				? new Ellipse2D.Float(10, 5, 200, 50)
				: new Rectangle(random.nextInt(20), random.nextInt(10), 100 + random.nextInt(200), 20 + random.nextInt(60));
			assertSame(IMAGE_TYPES[i % IMAGE_TYPES.length], randomText(), random.nextInt(280) - 40, random.nextInt(80) - 10, g ->
			{
				g.setFont(font);
				g.setClip(clip);
				g.translate(tx, ty);
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
			});
		}
	}

	private String randomText()
	{
		final StringBuilder text = new StringBuilder();
		for (int i = random.nextInt(25); i > 0; --i)
		{
			// sometimes a character which is left to Java2D
			text.append(random.nextInt(200) == 0 ? "\u00e9\u00a0\t\u05d0".charAt(random.nextInt(4)) : (char) (' ' + random.nextInt(95)));
		}
		return text.toString();
	}

	@Test
	public void testUnusualGraphics()
	{
		for (int i = 0; i < 20; ++i)
		{
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.scale(1.25, 1.25));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.rotate(.2));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.translate(.5, .25));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.setComposite(AlphaComposite.SrcOver.derive(.5f)));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON));
			assertSame(BufferedImage.TYPE_INT_RGB, "Some text", 20, 30, g -> g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON));
		}
	}

	/**
	 * The other tests would also pass if all text was left to Java2D
	 */
	@Test
	public void testFontsAreSupported()
	{
		final Graphics2D graphics = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB_PRE).createGraphics();
		OverlayUtil.setGraphicProperties(graphics);
		for (Font font : FONTS)
		{
			final boolean wholePixels = font.getFamily().startsWith("RuneScape");
			graphics.setFont(font);
			assertEquals(font.toString(), wholePixels, TextRasterizer.rasterize(graphics, "text", 10, 20, Color.RED, false));
			assertFalse(TextRasterizer.rasterize(graphics, "t\u00e9xt", 10, 20, Color.RED, false));
		}
	}

	@Test
	public void testLettersAreLoadedInBackground() throws InterruptedException
	{
		final Graphics2D graphics = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB).createGraphics();
		graphics.setFont(FontManager.getRunescapeFont().deriveFont(48f));
		assertFalse(TextRasterizer.rasterize(graphics, "text", 10, 20, Color.RED, false));
		boolean used = false;
		for (int i = 0; i < 1000 && !used; ++i)
		{
			used = TextRasterizer.rasterize(graphics, "text", 10, 20, Color.RED, false);
			Thread.sleep(i < 50 ? 0 : 5);
		}
		assertTrue(used);
	}

	private void assertSame(int type, String text, int x, int y, Consumer<Graphics2D> setup)
	{
		final int width = WIDTH + random.nextInt(3);
		final int[] background = random.ints(width * HEIGHT).map(p -> p >> 31 & (type == BufferedImage.TYPE_INT_ARGB_PRE ? p | 0xff000000 : p)).toArray();
		final Color color = new Color(random.nextInt(), random.nextBoolean());
		final boolean outline = random.nextInt(3) == 0;

		final BufferedImage expected = new BufferedImage(width, HEIGHT, type);
		final Graphics2D expectedGraphics = graphics(expected, background, setup);
		expectedGraphics.setColor(Color.BLACK);
		final int[][] offsets = outline ? new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}} : new int[][]{{1, 1}};
		for (int[] offset : offsets)
		{
			expectedGraphics.drawString(text, x + offset[0], y + offset[1]);
		}
		expectedGraphics.setColor(color);
		expectedGraphics.drawString(text, x, y);

		final BufferedImage actual = new BufferedImage(width, HEIGHT, type);
		final Graphics2D actualGraphics = graphics(actual, background, setup);
		TextRasterizer.render(actualGraphics, text, x, y, color, outline);

		assertArrayEquals(type + " " + text + " " + actualGraphics.getFont(), colors(expected), colors(actual));
		assertEquals(expectedGraphics.getPaint(), actualGraphics.getPaint());
		assertEquals(expectedGraphics.getComposite(), actualGraphics.getComposite());
		assertEquals(expectedGraphics.getRenderingHints(), actualGraphics.getRenderingHints());
		expectedGraphics.dispose();
		actualGraphics.dispose();
	}

	private Graphics2D graphics(BufferedImage image, int[] background, Consumer<Graphics2D> setup)
	{
		final Graphics2D graphics = image.createGraphics();
		OverlayUtil.setGraphicProperties(graphics);
		// PixelRasterizer takes another path for a graphics which was used before
		TextRasterizer.render(graphics, "text", 10, 20, Color.WHITE, false);
		System.arraycopy(background, 0, pixels(image), 0, background.length);
		graphics.setFont(FONTS[0]);
		setup.accept(graphics);
		return graphics;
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
}
