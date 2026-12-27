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
package net.runelite.client.plugins.worldhopper;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.http.api.worlds.World;
import net.runelite.http.api.worlds.WorldType;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class WorldSwitcherPanelTest
{
	@Mock
	private WorldHopperPlugin plugin;

	private int currentWorld = 301;
	private int lastWorld = 301;
	private int favorite;
	private final Map<Integer, Integer> pings = new HashMap<>();

	@Before
	public void before()
	{
		lenient().when(plugin.getCurrentWorld()).thenAnswer(a -> currentWorld);
		lenient().when(plugin.getLastWorld()).thenAnswer(a -> lastWorld);
		lenient().when(plugin.isFavorite(any())).thenAnswer(a -> a.<World>getArgument(0).getId() == favorite);
		lenient().when(plugin.getStoredPing(any())).thenAnswer(a -> pings.get(a.<World>getArgument(0).getId()));
	}

	private WorldSwitcherPanel panel()
	{
		WorldSwitcherPanel panel = new WorldSwitcherPanel(plugin);
		panel.setSubscriptionFilterMode(SubscriptionFilterMode.BOTH);
		panel.setRegionFilterMode(Collections.emptySet());
		panel.setWorldTypeFilters(Collections.emptySet());
		return panel;
	}

	private static List<World> worlds(int count, int players)
	{
		List<World> worlds = new ArrayList<>();
		for (int i = 0; i < count; i++)
		{
			worlds.add(World.builder()
				.id(301 + i)
				.types(i % 2 == 0 ? EnumSet.of(WorldType.MEMBERS) : EnumSet.noneOf(WorldType.class))
				.address("")
				.activity(i % 3 == 0 ? "-" : "Activity " + i)
				.players(players + i * 7 % 20)
				.build());
		}
		return worlds;
	}

	private static void describe(Component c, List<String> out)
	{
		if (c instanceof JLabel)
		{
			out.add(((JLabel) c).getText() + " " + c.getForeground());
		}
		else if (c instanceof WorldTableRow)
		{
			out.add("row " + c.getBackground());
		}
		if (c instanceof Container)
		{
			for (Component child : ((Container) c).getComponents())
			{
				describe(child, out);
			}
		}
	}

	private static List<String> describe(WorldSwitcherPanel panel)
	{
		List<String> out = new ArrayList<>();
		describe(panel, out);
		return out;
	}

	/**
	 * Everything the plugin does to the panel while a player hops worlds
	 */
	private void change(Consumer<Consumer<WorldSwitcherPanel>> panels)
	{
		panels.accept(p -> p.populate(worlds(12, 100), null));
		panels.accept(p -> p.updatePing(303, 40));
		pings.put(303, 41);
		pings.put(306, 90);
		panels.accept(p -> p.populate(worlds(10, 200), null));
		panels.accept(p -> p.updatePing(304, 55));
		panels.accept(p -> p.switchCurrentHighlight(305, 301));
		panels.accept(p -> p.updateListData(Collections.singletonMap(302, 1234)));
		panels.accept(WorldSwitcherPanel::hidePing);
		panels.accept(WorldSwitcherPanel::showPing);
		panels.accept(p -> p.updatePing(305, 12));
		favorite = 307;
		panels.accept(p -> p.updateFavoriteMenu(307, true));
		panels.accept(WorldSwitcherPanel::updateList);
	}

	@Test
	public void testChangesWhileClosed() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			WorldSwitcherPanel open = panel();
			open.onActivate();
			WorldSwitcherPanel closed = panel();
			List<String> empty = describe(closed);

			change(c ->
			{
				c.accept(open);
				c.accept(closed);
			});
			assertEquals("nothing is built while the panel is closed", empty, describe(closed));

			closed.onActivate();
			List<String> expected = describe(open);
			assertFalse(expected.equals(empty));
			assertEquals(expected, describe(closed));

			// and again with existing rows
			closed.onDeactivate();
			favorite = 0;
			List<String> before = describe(closed);
			change(c ->
			{
				c.accept(open);
				c.accept(closed);
			});
			assertEquals(before, describe(closed));
			closed.onActivate();
			assertEquals(describe(open), describe(closed));
		});
	}

	@Test
	public void testPingsHiddenWhenOpened() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			WorldSwitcherPanel open = panel();
			open.onActivate();
			WorldSwitcherPanel closed = panel();
			List<WorldSwitcherPanel> panels = Arrays.asList(open, closed);

			pings.put(303, 41);
			panels.forEach(p -> p.populate(worlds(10, 100), null));

			// the plugin has no stored pings while they are turned off
			pings.clear();
			panels.forEach(WorldSwitcherPanel::hidePing);
			closed.onActivate();
			assertEquals(describe(open), describe(closed));
			closed.onDeactivate();

			panels.forEach(WorldSwitcherPanel::showPing);
			closed.onActivate();
			assertEquals(describe(open), describe(closed));
		});
	}

	@Test
	public void testCurrentWorldChangedWhileClosed() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			WorldSwitcherPanel open = panel();
			open.onActivate();
			WorldSwitcherPanel closed = panel();
			List<WorldSwitcherPanel> panels = Arrays.asList(open, closed);

			lastWorld = 0;
			currentWorld = 302;
			panels.forEach(p -> p.populate(worlds(10, 100), null));
			panels.forEach(p -> p.switchCurrentHighlight(302, 0));
			lastWorld = 302;

			// another world is selected on the login screen
			currentWorld = 303;
			closed.onActivate();
			assertEquals(describe(open), describe(closed));
		});
	}
}
