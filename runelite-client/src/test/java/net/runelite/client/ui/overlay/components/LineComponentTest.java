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

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class LineComponentTest
{
	private static final String TEXT = "a rather long text for a panel";

	/**
	 * Lines are kept between frames, but the same text can be broken in other places
	 */
	@Test
	public void testWrappedTextDependsOnWidthAndFont()
	{
		final Font small = new Font(Font.DIALOG, Font.PLAIN, 10);
		final Font large = new Font(Font.DIALOG, Font.PLAIN, 20);
		final int[] expected = render(80, small, "first " + TEXT);
		render(80, small, TEXT);
		final int height = height(80, small);
		assertTrue(height(40, small) > height);
		assertTrue(height(80, large) > height);
		assertEquals(height, height(80, small));
		assertArrayEquals(expected, render(80, small, "first " + TEXT));
	}

	private static int height(int width, Font font)
	{
		final Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
		return component(width, font, TEXT).render(graphics).height;
	}

	private static int[] render(int width, Font font, String text)
	{
		final BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		component(width, font, text).render(image.createGraphics());
		return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
	}

	private static LineComponent component(int width, Font font, String text)
	{
		return LineComponent.builder()
			.left(text)
			.leftColor(Color.CYAN)
			.leftFont(font)
			.preferredSize(new Dimension(width, 0))
			.preferredLocation(new Point(2, 2))
			.build();
	}
}
