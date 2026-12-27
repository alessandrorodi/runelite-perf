/*
 * Copyright (c) 2026, runelite-perf contributors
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
package net.runelite.client.chat;

import com.google.common.util.concurrent.Uninterruptibles;
import com.google.inject.Guice;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.eventbus.EventBus;
import org.junit.After;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ChatCommandManagerTest
{
	private static final int COMMANDS = 200;

	@Bind
	ScheduledExecutorService sharedExecutor = Executors.newSingleThreadScheduledExecutor();

	ScheduledExecutorService otherExecutor = Executors.newSingleThreadScheduledExecutor();

	@Bind
	EventBus eventBus = new EventBus();

	@Mock
	@Bind
	ChatInputManager chatInputManager;

	@Inject
	ChatCommandManager chatCommandManager;

	private final List<String> ran = Collections.synchronizedList(new ArrayList<>());

	@Before
	public void before()
	{
		Guice.createInjector(BoundFieldModule.of(this)).injectMembers(this);
	}

	@After
	public void after()
	{
		sharedExecutor.shutdownNow();
		otherExecutor.shutdownNow();
	}

	private void say(String message)
	{
		ChatMessage chatMessage = new ChatMessage();
		chatMessage.setType(ChatMessageType.PUBLICCHAT);
		chatMessage.setMessage(message);
		eventBus.post(chatMessage);
	}

	/**
	 * External plugins may rely on their commands not running at the same time as their other tasks
	 */
	@Test(timeout = 10_000)
	public void testCommandsStayOrderedWithSharedExecutorByDefault() throws Exception
	{
		chatCommandManager.registerCommandAsync("!a", (m, s) -> ran.add(s));

		List<String> expected = new ArrayList<>();
		for (int i = 0; i < COMMANDS; i++)
		{
			String task = "task " + i;
			say("!a " + i);
			sharedExecutor.execute(() -> ran.add(task));
			expected.add("!a " + i);
			expected.add(task);
		}
		sharedExecutor.submit(() -> null).get();

		assertEquals(expected, ran);
	}

	@Test(timeout = 10_000)
	public void testCommandsStayOrderedOnOtherExecutor() throws Exception
	{
		chatCommandManager.registerCommandAsync("!a", (m, s) -> ran.add(s), null, otherExecutor);
		chatCommandManager.registerCommandAsync("!b", (m, s) -> ran.add(s), null, otherExecutor);

		List<String> expected = new ArrayList<>();
		for (int i = 0; i < COMMANDS; i++)
		{
			String message = (i % 2 == 0 ? "!a " : "!b ") + i;
			say(message);
			expected.add(message);
		}
		otherExecutor.submit(() -> null).get();

		assertEquals(expected, ran);
	}

	@Test(timeout = 10_000)
	public void testOtherExecutorDoesntBlockSharedExecutor() throws Exception
	{
		CountDownLatch response = new CountDownLatch(1);
		chatCommandManager.registerCommandAsync("!slow", (m, s) -> Uninterruptibles.awaitUninterruptibly(response), null, otherExecutor);

		try
		{
			say("!slow");
			sharedExecutor.submit(() -> null).get(5, TimeUnit.SECONDS);
		}
		finally
		{
			response.countDown();
		}
	}
}
