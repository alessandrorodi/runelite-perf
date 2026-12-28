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

import com.google.common.annotations.VisibleForTesting;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.concurrent.ForkJoinPool;

/**
 * Draws text with a shadow or an outline, with the same pixels as Java2D.
 *
 * <p>The letters of the RuneScape fonts are made of whole pixels, also with antialiasing, so all pixels of a letter get
 * the same color. They are taken from Java2D once for each font, and then blended directly. Java2D prepares every
 * string again, and does that two or five times for text with a shadow or an outline.
 *
 * <p>Fonts with partially covered pixels are left to Java2D, and so is text which is not printable ASCII, because Java2D
 * may have to arrange its characters.
 */
public final class TextRasterizer extends PixelRasterizer
{
	private static final int FIRST = ' ';
	private static final int LAST = '~';
	private static final int COUNT = LAST - FIRST + 1;
	private static final int MAX_FONTS = 16;
	private static final int MAX_FONT_SIZE = 64;
	private static final int MAX_LENGTH = 1000;
	private static final int MIN_DRAWS = 50; // before the letters of a font are loaded
	private static final int BLACK = 0xff000000;

	private static final TextRasterizer rasterizer = new TextRasterizer();
	private static final Letters[] fonts = new Letters[MAX_FONTS]; // the ones which were used last are first

	private Letters letters;
	private String text;
	private int x, y, width; // in device space
	private int color; // premultiplied
	private boolean outline;

	/**
	 * Draw text in black with an offset, and then in its color.
	 *
	 * @param outline whether to draw black text on all four sides, or only below and to the right
	 */
	public static void render(Graphics2D graphics, String text, int x, int y, Color color, boolean outline)
	{
		if (rasterize(graphics, text, x, y, color, outline))
		{
			graphics.setColor(color);
			return;
		}

		graphics.setColor(Color.BLACK);
		if (outline)
		{
			graphics.drawString(text, x, y + 1);
			graphics.drawString(text, x, y - 1);
			graphics.drawString(text, x + 1, y);
			graphics.drawString(text, x - 1, y);
		}
		else
		{
			graphics.drawString(text, x + 1, y + 1);
		}
		graphics.setColor(color);
		graphics.drawString(text, x, y);
	}

	/**
	 * @return false if nothing was drawn
	 */
	static synchronized boolean rasterize(Graphics2D graphics, String text, int x, int y, Color color, boolean outline)
	{
		if (color == null // Java2D keeps the previous color
			|| text.length() > MAX_LENGTH
			|| !isAscii(text)
			|| !isSupported(graphics)
			|| !isPlainText(graphics))
		{
			return false;
		}

		final Letters letters = getLetters(graphics.getFont());
		if (!letters.isUsable())
		{
			return false;
		}

		final AffineTransform transform = graphics.getTransform();
		final int width = letters.getWidth(text);
		rasterizer.letters = letters;
		rasterizer.text = text;
		rasterizer.x = x + (int) transform.getTranslateX();
		rasterizer.y = y + (int) transform.getTranslateY();
		rasterizer.width = width;
		rasterizer.color = premultiply(color);
		rasterizer.outline = outline;
		// one more pixel on each side for the shadow or outline
		rasterizer.draw(graphics,
			x - letters.left - 1, y - letters.ascent - 1,
			letters.left + width + letters.right + 2, letters.ascent + letters.descent + 2);
		return true;
	}

	/**
	 * Load the letters of a font now, and not in the background after it was used for a while
	 */
	@VisibleForTesting
	static synchronized void load(Font font)
	{
		final Letters letters = getLetters(font);
		letters.draws = MIN_DRAWS;
		letters.load();
	}

	private static boolean isAscii(String text)
	{
		for (int i = 0; i < text.length(); ++i)
		{
			final char c = text.charAt(i);
			if (c < FIRST || c > LAST)
			{
				return false;
			}
		}
		return true;
	}

	private static boolean isPlainText(Graphics2D graphics)
	{
		final Object antialiasing = graphics.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		return (antialiasing == RenderingHints.VALUE_TEXT_ANTIALIAS_DEFAULT || antialiasing == RenderingHints.VALUE_TEXT_ANTIALIAS_OFF)
			&& graphics.getRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS) != RenderingHints.VALUE_FRACTIONALMETRICS_ON;
	}

	/**
	 * Fonts are compared by identity, because fonts from different files are equal if they have the same name
	 */
	private static Letters getLetters(Font font)
	{
		int i = 0;
		while (i < MAX_FONTS - 1 && fonts[i] != null && fonts[i].font != font)
		{
			++i;
		}

		final Letters letters = fonts[i] != null && fonts[i].font == font ? fonts[i] : new Letters(font);
		System.arraycopy(fonts, 0, fonts, 1, i);
		fonts[0] = letters;
		return letters;
	}

	@Override
	protected void rasterize()
	{
		if (outline)
		{
			blendText(x, y + 1, BLACK);
			blendText(x, y - 1, BLACK);
			blendText(x + 1, y, BLACK);
			blendText(x - 1, y, BLACK);
		}
		else
		{
			blendText(x + 1, y + 1, BLACK);
		}
		blendText(x, y, color);
	}

	private void blendText(int x, int y, int src)
	{
		final Letters letters = this.letters;
		final int[] offsets = letters.getOffsets(getStride());
		final boolean inside = isInside(x - letters.left, y - letters.ascent, x + width + letters.right, y + letters.descent);
		for (int i = 0; i < text.length(); ++i)
		{
			final int c = text.charAt(i) - FIRST;
			final int from = letters.starts[c];
			final int to = letters.starts[c + 1];
			if (inside)
			{
				blendPixels(offsets, from, to, x, y, src);
			}
			else
			{
				for (int j = from; j < to; ++j)
				{
					final int pixelX = x + letters.xs[j];
					blendSolid(pixelX, pixelX + 1, y + letters.ys[j], src);
				}
			}
			x += letters.advances[c];
		}
	}

	/**
	 * The pixels of the letters of a font
	 */
	private static final class Letters
	{
		private final Font font;
		private int draws;
		private volatile boolean usable; // set last, because the letters are loaded by another thread

		private final int[] advances = new int[COUNT];
		private final int[] starts = new int[COUNT + 1]; // of each letter in the arrays below
		private int[] xs = new int[0]; // relative to the position of the letter
		private int[] ys = new int[0];
		private int[] offsets;
		private int stride;

		// how far pixels can be from the position of their letter, right and descent are exclusive
		private int left, right, ascent, descent;

		private Letters(Font font)
		{
			this.font = font;
		}

		private boolean isUsable()
		{
			if (draws < MIN_DRAWS && ++draws == MIN_DRAWS)
			{
				// this takes several milliseconds the first time
				ForkJoinPool.commonPool().execute(this::load);
			}
			return usable;
		}

		private int getWidth(String text)
		{
			int width = 0;
			for (int i = 0; i < text.length(); ++i)
			{
				width += advances[text.charAt(i) - FIRST];
			}
			return width;
		}

		private int[] getOffsets(int stride)
		{
			if (offsets == null || this.stride != stride)
			{
				offsets = new int[xs.length];
				for (int i = 0; i < offsets.length; ++i)
				{
					offsets[i] = ys[i] * stride + xs[i];
				}
				this.stride = stride;
			}
			return offsets;
		}

		private void load()
		{
			usable = !font.isTransformed()
				&& !font.hasLayoutAttributes()
				&& font.getSize2D() <= MAX_FONT_SIZE
				&& takeLetters();
		}

		/**
		 * @return false if text in this font can't be put together from its letters
		 */
		private boolean takeLetters()
		{
			final int margin = 2 * (int) Math.ceil(font.getSize2D()) + 8;
			final int size = margin * 2;
			final BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
			final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
			final Graphics2D graphics = image.createGraphics();
			graphics.setFont(font);
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			final FontMetrics metrics = graphics.getFontMetrics();
			int length = 0;
			for (int c = 0; c < COUNT; ++c)
			{
				final String letter = String.valueOf((char) (FIRST + c));
				advances[c] = metrics.stringWidth(letter);
				graphics.drawString(letter, margin, margin);
				for (int i = 0; i < pixels.length; ++i)
				{
					if (pixels[i] == 0)
					{
						continue;
					}
					if ((pixels[i] & 0xffffff) != 0xffffff)
					{
						return false;
					}
					pixels[i] = 0;

					if (length == xs.length)
					{
						xs = Arrays.copyOf(xs, length * 2 + 1024);
						ys = Arrays.copyOf(ys, length * 2 + 1024);
					}
					final int x = i % size - margin;
					final int y = i / size - margin;
					xs[length] = x;
					ys[length] = y;
					++length;
					left = Math.max(left, -x);
					right = Math.max(right, x + 1);
					ascent = Math.max(ascent, -y);
					descent = Math.max(descent, y + 1);
				}
				starts[c + 1] = length;
			}
			graphics.dispose();
			xs = Arrays.copyOf(xs, length);
			ys = Arrays.copyOf(ys, length);
			// a letter which reaches the edge may have been cut off
			return left < margin && right < margin && ascent < margin && descent < margin
				&& matchesJava(RenderingHints.VALUE_ANTIALIAS_ON)
				&& matchesJava(RenderingHints.VALUE_ANTIALIAS_OFF);
		}

		/**
		 * Compare all letters in one string
		 */
		private boolean matchesJava(Object antialiasing)
		{
			final StringBuilder text = new StringBuilder();
			for (int i = 0; i < COUNT; ++i)
			{
				// in an order where different letters are next to each other
				text.append((char) (FIRST + i * 37 % COUNT));
			}

			final int width = left + getWidth(text.toString()) + right;
			final int height = ascent + descent;
			final BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
			final Graphics2D graphics = image.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
			graphics.setFont(font);
			graphics.drawString(text.toString(), left, ascent);
			graphics.dispose();

			final int[] expected = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
			final boolean[] actual = new boolean[expected.length];
			int x = left;
			for (int i = 0; i < text.length(); ++i)
			{
				final int c = text.charAt(i) - FIRST;
				for (int j = starts[c]; j < starts[c + 1]; ++j)
				{
					actual[(ascent + ys[j]) * image.getWidth() + x + xs[j]] = true;
				}
				x += advances[c];
			}

			for (int i = 0; i < expected.length; ++i)
			{
				if ((expected[i] & 0xffffff) != (actual[i] ? 0xffffff : 0))
				{
					return false;
				}
			}
			return true;
		}
	}
}
