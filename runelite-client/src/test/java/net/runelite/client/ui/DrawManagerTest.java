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
package net.runelite.client.ui;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;

public class DrawManagerTest
{
	private final DrawManager drawManager = new DrawManager();
	private final Image frame = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
	private final List<Image> received = new ArrayList<>();

	private static Image unexpected()
	{
		fail("the image is not needed");
		return null;
	}

	@Test
	public void testImageArrivesLater()
	{
		List<Consumer<Image>> reads = new ArrayList<>();
		drawManager.requestNextFrameImage(image ->
		{
			throw new IllegalStateException("must not affect the next one");
		});
		drawManager.requestNextFrameImage(received::add);

		// both share one read, and nothing waits for the image
		drawManager.processDrawComplete(DrawManagerTest::unexpected, reads::add);
		drawManager.processDrawComplete(DrawManagerTest::unexpected, reads::add);
		assertEquals(1, reads.size());
		assertTrue(received.isEmpty());

		reads.get(0).accept(frame);
		assertEquals(Collections.singletonList(frame), received);
	}

	@Test
	public void testListenersGetTheImageImmediately()
	{
		drawManager.requestNextFrameListener(received::add);
		drawManager.processDrawComplete(() -> frame, consumer -> fail("not requested"));
		assertEquals(Collections.singletonList(frame), received);
	}

	@Test
	public void testRendererWithoutReader()
	{
		drawManager.requestNextFrameImage(received::add);
		drawManager.requestNextFrameListener(received::add);
		drawManager.processDrawComplete(() -> frame);
		drawManager.processDrawComplete(DrawManagerTest::unexpected);
		assertEquals(Arrays.asList(frame, frame), received);
	}
}
