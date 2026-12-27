/*
 * Copyright (c) 2022, Adam <Adam@sigterm.info>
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
package net.runelite.client.game;

import com.google.inject.Guice;
import com.google.inject.Inject;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpritePixels;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.http.api.item.ItemPrice;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ItemManagerTest
{
	@Inject
	private ItemManager itemManager;

	@Mock
	@Bind
	private Client client;

	@Mock
	@Bind
	private ScheduledExecutorService scheduledExecutorService;

	@Mock
	@Bind
	private ClientThread clientThread;

	@Mock
	@Bind
	private ItemClient itemClient;

	@Mock
	@Bind
	private RuneLiteConfig runeLiteConfig;

	@Before
	public void before()
	{
		Guice.createInjector(BoundFieldModule.of(this)).injectMembers(this);
		lenient().when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
	}

	@Test
	public void testGetWikiPrice()
	{
		ItemPrice itemPrice = new ItemPrice();
		itemPrice.setId(ItemID.YEW_SEED);
		itemPrice.setName("Yew seed");
		itemPrice.setPrice(47_975);
		itemPrice.setWikiPrice(50_754);
		assertEquals(itemPrice.getWikiPrice(), itemManager.getWikiPrice(itemPrice));
	}

	@Test
	public void testImagesAreLoadedOverSeveralTicks()
	{
		List<Integer> loaded = mockSprites(TimeUnit.MILLISECONDS.toNanos(1));

		List<AsyncBufferedImage> images = new ArrayList<>();
		List<Integer> expected = new ArrayList<>();
		List<Integer> notified = new ArrayList<>();
		for (int i = 0; i < 20; i++)
		{
			int id = i;
			expected.add(id);
			AsyncBufferedImage image = itemManager.getImage(id);
			image.onLoaded(() -> notified.add(id));
			images.add(image);
		}
		assertTrue("nothing is loaded outside of the client thread", loaded.isEmpty());
		assertEquals("one task loads all images", 1, invokes.size());

		tick();
		assertTrue("loaded " + loaded.size() + " in one tick", !loaded.isEmpty() && loaded.size() <= 4);

		// already requested images are ready when the client thread asks for them
		onClientThread = true;
		assertSame(images.get(19), itemManager.getImage(19));
		onClientThread = false;
		assertEquals(19, (int) loaded.get(loaded.size() - 1));
		expected.remove((Integer) 19);
		loaded.remove((Integer) 19);
		notified.remove((Integer) 19);

		for (int i = 0; i < 100 && !invokes.isEmpty(); i++)
		{
			tick();
		}
		assertEquals(expected, loaded);
		assertEquals(expected, notified);
		assertTrue(invokes.isEmpty());

		// the queue starts again after it ran empty
		itemManager.getImage(100);
		tick();
		assertEquals(100, (int) loaded.get(loaded.size() - 1));
	}

	@Test
	public void testImagesOnClientThreadAreLoadedImmediately()
	{
		List<Integer> loaded = mockSprites(0);
		onClientThread = true;
		itemManager.getImage(1);
		assertEquals(Collections.singletonList(1), loaded);
	}

	@Test
	public void testImagesWaitForTheCacheAndSurviveErrors()
	{
		List<Integer> loaded = mockSprites(0);
		when(client.getGameState()).thenReturn(GameState.STARTING);
		itemManager.getImage(1);
		itemManager.getImage(MISSING);
		itemManager.getImage(BROKEN);
		itemManager.getImage(2);
		tick();
		assertTrue(loaded.isEmpty());

		when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		for (int i = 0; i < 5; i++)
		{
			tick();
		}
		assertEquals(Arrays.asList(1, 2), loaded);
		assertEquals("the missing sprite is tried again each tick", 1, invokes.size());
	}

	private static final int MISSING = 1000;
	private static final int BROKEN = 1001;

	private final Deque<BooleanSupplier> invokes = new ArrayDeque<>();
	private boolean onClientThread;

	private List<Integer> mockSprites(long nanos)
	{
		List<Integer> loaded = new ArrayList<>();
		lenient().when(client.isClientThread()).thenAnswer(i -> onClientThread);
		lenient().when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		lenient().when(client.createItemSprite(anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyBoolean(), anyInt())).thenAnswer(i ->
		{
			int id = i.getArgument(0);
			if (id == BROKEN)
			{
				throw new IllegalStateException();
			}
			if (id == MISSING)
			{
				return null;
			}
			for (long end = System.nanoTime() + nanos; System.nanoTime() < end; )
			{
				Thread.onSpinWait();
			}
			loaded.add(id);
			return mock(SpritePixels.class);
		});
		lenient().doAnswer(i ->
		{
			BooleanSupplier r = i.getArgument(0);
			if (!onClientThread || !r.getAsBoolean())
			{
				invokes.add(r);
			}
			return null;
		}).when(clientThread).invoke(any(BooleanSupplier.class));
		lenient().doAnswer(i -> invokes.add(i.getArgument(0))).when(clientThread).invokeLater(any(BooleanSupplier.class));
		return loaded;
	}

	private void tick()
	{
		onClientThread = true;
		for (int i = invokes.size(); i > 0; i--)
		{
			BooleanSupplier r = invokes.poll();
			if (!r.getAsBoolean())
			{
				invokes.add(r);
			}
		}
		onClientThread = false;
	}
}
