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
package net.runelite.client.plugins.loottracker;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.SwingUtil;
import net.runelite.http.api.loottracker.LootRecordType;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class LootTrackerPanelTest
{
	private static final int SOURCES = 8;

	@Mock
	private ItemManager itemManager;
	@Mock
	private ClientThread clientThread;
	@Mock
	private LootTrackerPlugin plugin;

	private final Set<String> ignoredItems = new TreeSet<>();
	private final Set<String> ignoredEvents = new TreeSet<>();
	private LootTrackerPriceType priceType = LootTrackerPriceType.GRAND_EXCHANGE;
	private boolean showPriceType;

	private final LootTrackerConfig config = new LootTrackerConfig()
	{
		@Override
		public LootTrackerPriceType priceType()
		{
			return priceType;
		}

		@Override
		public boolean showPriceType()
		{
			return showPriceType;
		}

		@Override
		public void setIgnoredItems(String key)
		{
		}

		@Override
		public void setIgnoredEvents(String key)
		{
		}
	};

	@Before
	public void before()
	{
		lenient().when(itemManager.getImage(anyInt(), anyInt(), anyBoolean()))
			.thenAnswer(i -> new AsyncBufferedImage(clientThread, 36, 32, BufferedImage.TYPE_INT_ARGB));
		lenient().when(plugin.isIgnored(anyString())).thenAnswer(i -> ignoredItems.contains(i.<String>getArgument(0)));
		lenient().when(plugin.isEventIgnored(anyString())).thenAnswer(i -> ignoredEvents.contains(i.<String>getArgument(0)));
	}

	/**
	 * Applies the same random updates to a panel that is always open, which updates immediately, and to one that is
	 * opened and closed. Both must look the same whenever the second one is open.
	 */
	@Test
	public void testOpenedLater() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			for (int seed = 0; seed < Integer.getInteger("lootTestIterations", 60); ++seed)
			{
				compare(new Random(seed), "seed " + seed);
			}
		});
	}

	private void compare(Random random, String message)
	{
		ignoredItems.clear();
		ignoredEvents.clear();

		LootTrackerPanel expected = new LootTrackerPanel(plugin, itemManager, config);
		LootTrackerPanel actual = new LootTrackerPanel(plugin, itemManager, config);
		expected.onActivate();
		// one box at a time
		actual.buildStepNanos = 0;
		boolean open = false;

		for (int step = 0; step < 60; ++step)
		{
			boolean built = random.nextBoolean();
			if (built)
			{
				finishBuilding();
			}
			else if (random.nextBoolean())
			{
				SwingUtil.pumpPendingEvents();
			}

			// the last cases need an open panel
			int action = random.nextInt(open ? 13 : 10);
			if (action < 4)
			{
				String name = "Source " + random.nextInt(SOURCES);
				long items = random.nextLong();
				int level = random.nextInt(3);
				expected.add(name, LootRecordType.NPC, level, items(items), 1);
				actual.add(name, LootRecordType.NPC, level, items(items), 1);
			}
			else if (action == 4)
			{
				String name = "Source " + random.nextInt(SOURCES);
				long items = random.nextLong();
				expected.addRecords(Collections.singleton(new LootTrackerRecord(name, "", LootRecordType.NPC, items(items), 3)));
				actual.addRecords(Collections.singleton(new LootTrackerRecord(name, "", LootRecordType.NPC, items(items), 3)));
			}
			else if (action == 5)
			{
				if (random.nextBoolean())
				{
					toggle(ignoredEvents, "Source " + random.nextInt(SOURCES));
				}
				else
				{
					toggle(ignoredItems, "Item " + random.nextInt(SOURCES));
				}
				expected.updateIgnoredRecords();
				actual.updateIgnoredRecords();
			}
			else if (action == 6)
			{
				priceType = random.nextBoolean() ? LootTrackerPriceType.GRAND_EXCHANGE : LootTrackerPriceType.HIGH_ALCHEMY;
				showPriceType = random.nextBoolean();
				expected.rebuild();
				actual.rebuild();
			}
			else if (action == 7)
			{
				if (random.nextInt(4) == 0)
				{
					// switch profile
					expected.clearRecords();
					actual.clearRecords();
					expected.addRecords(Collections.emptyList());
					actual.addRecords(Collections.emptyList());
				}
			}
			else if (action < 10)
			{
				open = !open;
				if (open)
				{
					actual.onActivate();
					SwingUtil.pumpPendingEvents();
				}
				else
				{
					actual.onDeactivate();
				}
			}
			else
			{
				// while boxes are being built, only the first one is there for sure
				int target = built || random.nextBoolean() ? random.nextInt(1000) : 0;
				if (!built && target % 2 == 0)
				{
					target = 0;
				}
				boolean details = random.nextInt(4) == 0;
				click(expected, target, details);
				click(actual, target, details);
			}

			if (open && random.nextBoolean())
			{
				finishBuilding();
				assertEquals(message + " step " + step, describe(expected), describe(actual));
			}

			for (int i = 0; i < SOURCES; ++i)
			{
				assertEquals(expected.hasRecord(LootRecordType.NPC, "Source " + i), actual.hasRecord(LootRecordType.NPC, "Source " + i));
			}
		}

		if (!open)
		{
			actual.onActivate();
		}
		finishBuilding();
		assertEquals(message, describe(expected), describe(actual));
	}

	@Test
	public void testClosedPanelBuildsNothing() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LootTrackerPanel panel = new LootTrackerPanel(plugin, itemManager, config);
			panel.addRecords(Collections.singleton(new LootTrackerRecord("Source 1", "", LootRecordType.NPC, items(1), 3)));
			panel.add("Source 2", LootRecordType.NPC, 0, items(2), 1);
			verify(itemManager, never()).getImage(anyInt(), anyInt(), anyBoolean());

			panel.onActivate();
			finishBuilding();
			String text = describe(panel);
			assertTrue(text, text.contains("Source 1"));
			assertTrue(text, text.contains("Source 2"));
		});
	}

	/**
	 * The totals stay once loot was shown, even if all of it is removed before the panel is opened
	 */
	@Test
	public void testRemovedWhileClosed() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LootTrackerPanel expected = new LootTrackerPanel(plugin, itemManager, config);
			LootTrackerPanel actual = new LootTrackerPanel(plugin, itemManager, config);
			expected.onActivate();
			for (LootTrackerPanel panel : new LootTrackerPanel[]{expected, actual})
			{
				panel.addRecords(Collections.singleton(new LootTrackerRecord("Source 1", "", LootRecordType.NPC, items(1), 3)));
				panel.clearRecords();
				panel.addRecords(Collections.emptyList());
			}
			actual.onActivate();
			finishBuilding();
			assertEquals(describe(expected), describe(actual));
		});
	}

	/**
	 * Without grouping, the box of a kill stays after its record is dropped
	 */
	@Test
	public void testDroppedSessionRecords() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LootTrackerPanel expected = new LootTrackerPanel(plugin, itemManager, config);
			LootTrackerPanel actual = new LootTrackerPanel(plugin, itemManager, config);
			ignoredEvents.add("Source 2");
			for (LootTrackerPanel panel : new LootTrackerPanel[]{expected, actual})
			{
				panel.onActivate();
				panel.add("Source 1", LootRecordType.NPC, 0, items(1), 1);
				components(panel).stream()
					.filter(c -> "Show each kill separately".equals(c.getToolTipText()))
					.forEach(c -> ((AbstractButton) c).doClick(0));
			}

			actual.onDeactivate();
			for (LootTrackerPanel panel : new LootTrackerPanel[]{expected, actual})
			{
				panel.rebuild();
				for (int i = 0; i < 1100; ++i)
				{
					panel.add("Source 2", LootRecordType.NPC, 0, items(2), 1);
				}
			}
			actual.onActivate();

			String text = describe(expected);
			assertTrue(text, text.contains("Source 1"));
			assertEquals(text, describe(actual));
		});
	}

	/**
	 * Other events are handled between the boxes, and loot which arrives then goes to the top
	 */
	@Test
	public void testBuiltInSteps() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LootTrackerPanel panel = new LootTrackerPanel(plugin, itemManager, config);
			panel.buildStepNanos = 0;
			for (int i = 0; i < 5; ++i)
			{
				panel.add("Source " + i, LootRecordType.NPC, 0, items(i * 7 + 1), 1);
			}

			panel.onActivate();
			assertEquals(Collections.emptyList(), titles(panel));
			SwingUtil.pumpPendingEvents();
			assertEquals(Arrays.asList("Source 4"), titles(panel));
			SwingUtil.pumpPendingEvents();
			assertEquals(Arrays.asList("Source 4", "Source 3"), titles(panel));

			// not all boxes are collapsed as long as some are missing
			components(panel).stream()
				.filter(c -> c instanceof LootTrackerBox)
				.forEach(c -> ((LootTrackerBox) c).collapse());
			panel.updateCollapseText();
			assertTrue(components(panel).stream().anyMatch(c -> "Collapse All".equals(c.getToolTipText())));

			panel.add("Source 1", LootRecordType.NPC, 0, items(3), 1);
			panel.add("Source 5", LootRecordType.NPC, 0, items(3), 1);
			assertEquals(Arrays.asList("Source 5", "Source 1", "Source 4", "Source 3"), titles(panel));

			finishBuilding();
			assertEquals(Arrays.asList("Source 5", "Source 1", "Source 4", "Source 3", "Source 2", "Source 0"), titles(panel));
		});
	}

	/**
	 * Removing the old boxes runs queued events, which can turn off grouping
	 */
	@Test
	public void testUngroupedWhileOpening() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LootTrackerPanel panel = new LootTrackerPanel(plugin, itemManager, config);
			panel.onActivate();
			for (int i = 0; i < 6; ++i)
			{
				panel.add("Source " + i % 3, LootRecordType.NPC, 0, items(i * 7 + 1), 1);
			}
			assertEquals(3, titles(panel).size());

			panel.onDeactivate();
			panel.rebuild();
			AbstractButton single = (AbstractButton) components(panel).stream()
				.filter(c -> "Show each kill separately".equals(c.getToolTipText()))
				.findFirst()
				.get();
			SwingUtilities.invokeLater(() -> single.doClick(0));
			panel.onActivate();
			finishBuilding();
			assertEquals(6, titles(panel).size());
		});
	}

	private static List<String> titles(LootTrackerPanel panel)
	{
		return components(panel).stream()
			.filter(c -> c instanceof LootTrackerBox)
			.map(c -> components(c).stream()
				.filter(l -> l instanceof JLabel)
				.map(l -> ((JLabel) l).getText())
				.findFirst()
				.get())
			.collect(Collectors.toList());
	}

	@Test
	public void testToggleItem() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LootTrackerPanel panel = new LootTrackerPanel(plugin, itemManager, config);
			panel.onActivate();
			LootTrackerItem item = new LootTrackerItem(1, "Item 1", 1, 1, 1, false);
			panel.add("Source 1", LootRecordType.NPC, 0, new LootTrackerItem[]{item}, 1);

			List<AbstractButton> toggles = components(panel).stream()
				.map(JComponent::getComponentPopupMenu)
				.filter(menu -> menu != null)
				// labels return the menu of the slot they are in
				.distinct()
				.map(menu -> (AbstractButton) menu.getComponent(0))
				.filter(button -> button.getText().equals("Toggle item"))
				.collect(Collectors.toList());
			assertEquals(1, toggles.size());
			toggles.get(0).doClick(0);
			assertTrue(item.isIgnored());
			verify(plugin).toggleItem("Item 1", true);
		});
	}

	/**
	 * Runs events for long enough to build all boxes, each time at least one
	 */
	private static void finishBuilding()
	{
		for (int i = 0; i < SOURCES + 2; ++i)
		{
			SwingUtil.pumpPendingEvents();
		}
	}

	private static void toggle(Set<String> set, String value)
	{
		if (!set.remove(value))
		{
			set.add(value);
		}
	}

	private static LootTrackerItem[] items(long seed)
	{
		Random random = new Random(seed);
		LootTrackerItem[] items = new LootTrackerItem[random.nextInt(7)];
		for (int i = 0; i < items.length; ++i)
		{
			int id = random.nextInt(SOURCES);
			items[i] = new LootTrackerItem(id, "Item " + id, 1 + random.nextInt(1000), id * 37, id * 23, false);
		}
		return items;
	}

	/**
	 * Clicks a button of the panel, collapses or expands a box, or opens the details of a box
	 */
	private static void click(LootTrackerPanel panel, int target, boolean details)
	{
		List<LootTrackerBox> boxes = components(panel).stream()
			.filter(c -> c instanceof LootTrackerBox)
			.map(c -> (LootTrackerBox) c)
			.collect(Collectors.toList());

		if (target % 2 == 1 || boxes.isEmpty())
		{
			List<AbstractButton> buttons = components(panel).stream()
				.filter(c -> c instanceof AbstractButton && c.isVisible())
				.map(c -> (AbstractButton) c)
				.collect(Collectors.toList());
			buttons.get(target / 2 % buttons.size()).doClick(0);
			return;
		}

		LootTrackerBox box = boxes.get(target / 2 % boxes.size());
		if (details)
		{
			// the menu is: hide loot, reset, view details
			((AbstractButton) box.getComponentPopupMenu().getComponent(2)).doClick(0);
		}
		else if (box.isCollapsed())
		{
			box.expand();
			panel.updateCollapseText();
		}
		else
		{
			box.collapse();
			panel.updateCollapseText();
		}
	}

	private static List<JComponent> components(Container container)
	{
		List<JComponent> components = new ArrayList<>();
		for (Component component : container.getComponents())
		{
			if (component instanceof JComponent)
			{
				components.add((JComponent) component);
				components.addAll(components((JComponent) component));
			}
		}
		return components;
	}

	private static String describe(LootTrackerPanel panel)
	{
		StringBuilder sb = new StringBuilder();
		for (JComponent c : components(panel))
		{
			sb.append(c.getClass().getSimpleName())
				.append(' ').append(c.isVisible())
				.append(' ').append(c.getBackground())
				.append(' ').append(c.getForeground())
				.append(' ').append(c.getPreferredSize())
				.append(' ').append(c.getToolTipText());
			if (c instanceof JLabel)
			{
				sb.append(' ').append(((JLabel) c).getText())
					.append(' ').append(((JLabel) c).getIcon() != null);
			}
			else if (c instanceof AbstractButton)
			{
				sb.append(' ').append(((AbstractButton) c).isSelected());
			}

			JPopupMenu menu = c.getComponentPopupMenu();
			if (menu != null)
			{
				for (Component item : menu.getComponents())
				{
					sb.append(" [").append(((AbstractButton) item).getText()).append(']');
				}
			}
			sb.append('\n');
		}
		return sb.toString();
	}
}
