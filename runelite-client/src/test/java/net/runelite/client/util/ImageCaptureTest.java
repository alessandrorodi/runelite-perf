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
package net.runelite.client.util;

import java.awt.image.BufferedImage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.Notifier;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ClientShutdown;
import net.runelite.client.ui.ClientUI;
import net.runelite.client.ui.DrawManager;
import org.junit.After;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ImageCaptureTest
{
	@Mock
	private Client client;
	@Mock
	private Notifier notifier;
	@Mock
	private ClientUI clientUi;

	private final DrawManager drawManager = new DrawManager();
	private final EventBus eventBus = new EventBus();
	private final ExecutorService executor = Executors.newSingleThreadExecutor();
	private final CountDownLatch saving = new CountDownLatch(1);
	private final CountDownLatch finishSaving = new CountDownLatch(1);
	private final List<Thread> savedOn = Collections.synchronizedList(new ArrayList<>());

	private ImageCapture imageCapture;

	@Before
	public void before()
	{
		imageCapture = new ImageCapture(client, notifier, clientUi, drawManager, executor, eventBus);
		// saving starts by checking for the login screen, and stops there
		when(client.getGameState()).thenAnswer(i ->
		{
			saving.countDown();
			finishSaving.await();
			savedOn.add(Thread.currentThread());
			return GameState.LOGIN_SCREEN;
		});
	}

	@After
	public void after()
	{
		finishSaving.countDown();
		executor.shutdownNow();
	}

	@Test(timeout = 10_000)
	public void testSavedInBackground() throws Exception
	{
		imageCapture.takeScreenshot(null, "first", false, false, false);
		imageCapture.takeScreenshot(null, "second", false, false, false);

		// this returns although the screenshots can't be saved yet
		drawManager.processDrawComplete(() -> new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB));
		saving.await();
		assertTrue(savedOn.isEmpty());

		ClientShutdown shutdown = new ClientShutdown();
		eventBus.post(shutdown);
		finishSaving.countDown();
		shutdown.waitForAllConsumers(Duration.ofSeconds(10));

		// closing the client waits for both
		assertEquals(2, savedOn.size());
		assertNotSame(Thread.currentThread(), savedOn.get(0));
	}

	/**
	 * The gpu plugin creates images on the same thread, before each of them is saved
	 */
	@Test(timeout = 10_000)
	public void testImagesCreatedInBackground() throws Exception
	{
		for (int i = 0; i < 3; ++i)
		{
			imageCapture.takeScreenshot(null, "image " + i, false, false, false);
			drawManager.processDrawComplete(() -> null, consumer ->
				executor.submit(() -> consumer.accept(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB))));
			// the others are still waiting for their image when the client closes
			saving.await();
		}

		ClientShutdown shutdown = new ClientShutdown();
		eventBus.post(shutdown);
		finishSaving.countDown();
		shutdown.waitForAllConsumers(Duration.ofSeconds(10));
		assertEquals(3, savedOn.size());
	}
}
