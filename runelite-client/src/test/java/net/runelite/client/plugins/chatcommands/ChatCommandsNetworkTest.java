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
package net.runelite.client.plugins.chatcommands;

import com.google.common.util.concurrent.Uninterruptibles;
import com.google.inject.Guice;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Named;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.MessageNode;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatClient;
import net.runelite.client.config.ChatColorConfig;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ChatboxInput;
import net.runelite.client.game.ItemManager;
import net.runelite.client.hiscore.HiscoreClient;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

/**
 * Runs the chat commands on real executors
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class ChatCommandsNetworkTest
{
	private static final String PLAYER_NAME = "Adam";

	@Bind
	ScheduledExecutorService sharedExecutor = Executors.newSingleThreadScheduledExecutor();

	@Bind
	@Named("networkExecutor")
	ExecutorService networkExecutor = Executors.newSingleThreadExecutor();

	@Bind
	EventBus eventBus = new EventBus();

	@Mock
	@Bind
	Client client;

	@Mock
	@Bind
	ClientThread clientThread;

	@Mock
	@Bind
	ConfigManager configManager;

	@Mock
	@Bind
	ChatColorConfig chatColorConfig;

	@Mock
	@Bind
	HiscoreClient hiscoreClient;

	@Mock
	@Bind
	ChatClient chatClient;

	@Mock
	@Bind
	RuneLiteConfig runeLiteConfig;

	@Mock
	@Bind
	ItemManager itemManager;

	@Mock
	@Bind
	ChatCommandsConfig config;

	@Inject
	ChatCommandsPlugin plugin;

	@Before
	public void before()
	{
		Guice.createInjector(BoundFieldModule.of(this)).injectMembers(this);

		Player player = mock(Player.class);
		when(player.getName()).thenReturn(PLAYER_NAME);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(300);
		when(config.qp()).thenReturn(true);

		plugin.startUp();
	}

	@After
	public void after()
	{
		plugin.shutDown();
		sharedExecutor.shutdownNow();
		networkExecutor.shutdownNow();
	}

	private void someoneSays(String message)
	{
		ChatMessage chatMessage = new ChatMessage();
		chatMessage.setType(ChatMessageType.PUBLICCHAT);
		chatMessage.setName(PLAYER_NAME);
		chatMessage.setMessage(message);
		chatMessage.setMessageNode(mock(MessageNode.class));
		eventBus.post(chatMessage);
	}

	@Test(timeout = 10_000)
	public void testSlowLookupDoesntBlockSharedExecutor() throws Exception
	{
		CountDownLatch requested = new CountDownLatch(1);
		CountDownLatch response = new CountDownLatch(1);
		when(chatClient.get(PLAYER_NAME, "qp")).thenAnswer(a ->
		{
			requested.countDown();
			Uninterruptibles.awaitUninterruptibly(response);
			return 300d;
		});

		try
		{
			someoneSays("!qp");
			requested.await();
			sharedExecutor.submit(() -> null).get(5, TimeUnit.SECONDS);
		}
		finally
		{
			response.countDown();
		}
	}

	/**
	 * Our own value has to reach the server before the lookup for our message
	 */
	@Test(timeout = 10_000)
	public void testSubmitRunsBeforeLookup() throws Exception
	{
		CountDownLatch lookedUp = new CountDownLatch(1);
		when(chatClient.submit(PLAYER_NAME, "qp", 300)).thenAnswer(a ->
		{
			// give the lookup a chance to overtake
			Thread.sleep(100);
			return true;
		});
		when(chatClient.get(PLAYER_NAME, "qp")).thenAnswer(a ->
		{
			lookedUp.countDown();
			return 300d;
		});

		CountDownLatch resumed = new CountDownLatch(1);
		eventBus.post(new ChatboxInput("!qp", 0, resumed::countDown));
		someoneSays("!qp");

		resumed.await();
		lookedUp.await();
		InOrder order = inOrder(chatClient);
		order.verify(chatClient).submit(PLAYER_NAME, "qp", 300);
		order.verify(chatClient).get(PLAYER_NAME, "qp");
	}
}
