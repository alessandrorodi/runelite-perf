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
package net.runelite.client.game.chatbox;

import com.google.inject.Guice;
import com.google.inject.Inject;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.api.FontTypeFace;
import net.runelite.api.ItemComposition;
import net.runelite.api.Point;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import org.mockito.Mock;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;
import org.mockito.junit.MockitoJUnitRunner;
import org.mockito.quality.Strictness;

@RunWith(MockitoJUnitRunner.class)
public class ChatboxItemSearchTest
{
	private static final int ITEMS = 2000;
	private static final int MAX_RESULTS = 24;
	private static final String[] WORDS = {"Rune", "dragon", "Platebody", "sword", "arrow", "Oak", "null"};

	@Inject
	private ChatboxItemSearch search;

	@Mock
	@Bind
	private Client client;

	@Mock
	@Bind
	private ClientThread clientThread;

	@Mock
	@Bind
	private ItemManager itemManager;

	@Mock
	@Bind
	private ChatboxPanelManager chatboxPanelManager;

	private final Deque<BooleanSupplier> invokes = new ArrayDeque<>();
	private final String[] names = new String[ITEMS];
	private final int[] canonical = new int[ITEMS];
	private final int[] models = new int[ITEMS];
	private final ItemComposition[] items = new ItemComposition[ITEMS];
	private final List<Integer> shown = new ArrayList<>();
	private int reads;
	private long readNanos;
	private int world = 301;

	@Before
	public void before()
	{
		Guice.createInjector(BoundFieldModule.of(this)).injectMembers(this);

		Random random = new Random(42);
		for (int i = 0; i < ITEMS; i++)
		{
			names[i] = WORDS[random.nextInt(WORDS.length)];
			if (!names[i].equals("null"))
			{
				names[i] += " " + WORDS[random.nextInt(WORDS.length)] + (random.nextBoolean() ? " " + i : "");
			}
			canonical[i] = random.nextInt(4) == 0 ? random.nextInt(ITEMS) : i;
			models[i] = random.nextInt(ITEMS / 2);

			int id = i;
			items[i] = mock(ItemComposition.class, withSettings().stubOnly().strictness(Strictness.LENIENT));
			lenient().when(items[i].getId()).thenReturn(i);
			lenient().when(items[i].getName()).thenAnswer(a -> world == 301 ? names[id] : "Members object");
			lenient().when(items[i].getInventoryModel()).thenReturn(models[i]);
		}

		lenient().when(client.getItemCount()).thenReturn(ITEMS);
		lenient().when(client.getWorld()).thenAnswer(a -> world);
		lenient().when(itemManager.canonicalize(anyInt())).thenAnswer(a ->
		{
			reads++;
			for (long end = System.nanoTime() + readNanos; System.nanoTime() < end; )
			{
				Thread.onSpinWait();
			}
			return canonical[(int) a.getArgument(0)];
		});
		lenient().when(itemManager.getItemComposition(anyInt())).thenAnswer(a -> items[(int) a.getArgument(0)]);

		Widget container = mock(Widget.class);
		lenient().when(chatboxPanelManager.getContainerWidget()).thenReturn(container);
		lenient().when(container.getCanvasLocation()).thenReturn(new Point(0, 0));
		lenient().doAnswer(a ->
		{
			shown.clear();
			return null;
		}).when(container).deleteAllChildren();
		lenient().when(container.createChild(anyInt(), anyInt())).thenAnswer(a ->
		{
			Widget child = mock(Widget.class);
			lenient().when(child.getFont()).thenReturn(mock(FontTypeFace.class));
			lenient().when(child.getCanvasLocation()).thenReturn(new Point(0, 0));
			lenient().when(child.setItemId(anyInt())).thenAnswer(b ->
			{
				shown.add(b.getArgument(0));
				return child;
			});
			return child;
		});

		doAnswer(a ->
		{
			Runnable r = a.getArgument(0);
			return invokes.add(() ->
			{
				r.run();
				return true;
			});
		}).when(clientThread).invokeLater(any(Runnable.class));
		lenient().doAnswer(a -> invokes.add(a.getArgument(0))).when(clientThread).invokeLater(any(BooleanSupplier.class));
	}

	/**
	 * The search as it was before items were read ahead: look at every item, in order
	 */
	private List<Integer> expected(String text)
	{
		List<Integer> results = new ArrayList<>();
		Set<Integer> icons = new HashSet<>();
		if (text.isEmpty())
		{
			return results;
		}
		for (int i = 0; i < ITEMS && results.size() < MAX_RESULTS; i++)
		{
			int id = canonical[i];
			String name = items[id].getName().toLowerCase();
			if (!name.equals("null") && name.contains(text.toLowerCase()) && !results.contains(id) && icons.add(models[id]))
			{
				results.add(id);
			}
		}
		return results;
	}

	private void type(String text)
	{
		search.value(text);
		search.getOnChanged().accept(text);
	}

	private int finish()
	{
		int ticks = 0;
		while (!invokes.isEmpty())
		{
			assertTrue("search doesn't finish", ++ticks < 10_000);
			tick();
		}
		return ticks;
	}

	private void tick()
	{
		for (int i = invokes.size(); i > 0; i--)
		{
			BooleanSupplier r = invokes.poll();
			if (!r.getAsBoolean())
			{
				invokes.add(r);
			}
		}
	}

	@Test
	public void testResults()
	{
		search.open();
		for (String text : Arrays.asList("R", "ru", "rune", "Rune pl", "rune platebody 1", "rune platebody 1234567", "dragon", "null", "", "oak", "d"))
		{
			type(text);
			finish();
			assertEquals(text, expected(text), shown);
		}
		assertEquals("each item is read once", ITEMS, reads);
	}

	@Test
	public void testSlowItemsAreReadOverSeveralTicks()
	{
		readNanos = TimeUnit.MICROSECONDS.toNanos(50);
		search.open();
		type("rune 19");
		tick();
		assertTrue("read " + reads + " items", reads < ITEMS / 2);

		// typing on while the first search still runs only shows the last one
		type("oak 19");
		finish();
		assertEquals(expected("oak 19"), shown);
		assertEquals(ITEMS, reads);
	}

	@Test
	public void testNamesAreReadAgainOnAnotherWorld()
	{
		search.open();
		type("rune");
		finish();
		world = 302;
		type("rune");
		finish();
		assertEquals(Collections.emptyList(), shown);
		type("members");
		finish();
		assertEquals(expected("members"), shown);
	}

	@Test
	public void testCloseAndReopen()
	{
		readNanos = TimeUnit.MICROSECONDS.toNanos(50);
		search.open();
		type("rune 19");
		search.close();
		finish();
		assertTrue("the search stops when it is closed", reads < ITEMS / 2);

		readNanos = 0;
		search.open();
		type("rune 19");
		finish();
		assertEquals(expected("rune 19"), shown);
	}

	@Test
	public void testSearchWorksAfterAnError()
	{
		readNanos = TimeUnit.MICROSECONDS.toNanos(50);
		search.open();
		type("oak");
		Widget container = chatboxPanelManager.getContainerWidget();
		when(chatboxPanelManager.getContainerWidget()).thenReturn(null);
		int errors = 0;
		for (int i = 0; i < 10_000 && !invokes.isEmpty(); i++)
		{
			// like ClientThread, drop a task which fails
			BooleanSupplier r = invokes.poll();
			try
			{
				if (!r.getAsBoolean())
				{
					invokes.add(r);
				}
			}
			catch (NullPointerException e)
			{
				errors++;
			}
		}
		assertTrue("errors " + errors, errors > 0);

		when(chatboxPanelManager.getContainerWidget()).thenReturn(container);
		search.close();
		search.open();
		type("oak");
		finish();
		assertEquals(expected("oak"), shown);
	}
}
