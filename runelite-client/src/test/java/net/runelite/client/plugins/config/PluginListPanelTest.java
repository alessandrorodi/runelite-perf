/*
 * Copyright (c) 2019 Abex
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
package net.runelite.client.plugins.config;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.SwingUtilities;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.externalplugins.ExternalPluginManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PluginListPanelTest
{
	@PluginDescriptor(name = "Banana")
	private static class BananaPlugin extends Plugin
	{
	}

	@PluginDescriptor(name = "Apple")
	private static class ApplePlugin extends Plugin
	{
	}

	@PluginDescriptor(name = "Cherry")
	private static class CherryPlugin extends Plugin
	{
	}

	private final Plugin banana = new BananaPlugin();
	private final Plugin apple = new ApplePlugin();
	private final Plugin cherry = new CherryPlugin();
	private final Set<Plugin> active = new HashSet<>();

	private PluginListPanel panel;

	@Before
	public void before() throws Exception
	{
		ConfigManager configManager = mock(ConfigManager.class);
		when(configManager.getConfiguration("runelite", "pinnedPlugins")).thenReturn("Cherry");

		PluginManager pluginManager = mock(PluginManager.class);
		when(pluginManager.getPlugins()).thenReturn(Arrays.asList(banana, apple, cherry));
		when(pluginManager.isPluginActive(any(Plugin.class))).thenAnswer(i -> active.contains(i.<Plugin>getArgument(0)));

		SwingUtilities.invokeAndWait(() ->
		{
			panel = new PluginListPanel(configManager, pluginManager, mock(ExternalPluginManager.class), new EventBus(), () -> null);
		});
	}

	@Test
	public void testBuiltWhenOpened() throws Exception
	{
		assertEquals(Collections.emptyList(), rows());

		// changes before the list exists show up once it is built
		active.add(banana);
		change(banana, true);
		assertEquals(Collections.emptyList(), rows());

		open();
		assertEquals(Arrays.asList("Cherry off", "Apple off", "Banana on"), rows());

		// opening it again keeps the rows
		List<PluginListItem> items = items();
		open();
		assertEquals(items, items());
	}

	@Test
	public void testOpenConfigurationPanelBuildsList() throws Exception
	{
		// there is no such plugin, so this only looks for it
		SwingUtilities.invokeAndWait(() -> panel.openConfigurationPanel("Durian"));
		assertEquals(Arrays.asList("Cherry off", "Apple off", "Banana off"), rows());
	}

	@Test
	public void testPluginChanged() throws Exception
	{
		open();
		assertEquals(Arrays.asList("Cherry off", "Apple off", "Banana off"), rows());

		active.add(banana);
		change(banana, true);
		assertEquals(Arrays.asList("Cherry off", "Apple off", "Banana on"), rows());

		active.add(apple);
		active.remove(banana);
		change(apple, true);
		change(banana, false);
		assertEquals(Arrays.asList("Cherry off", "Apple on", "Banana off"), rows());

		assertSameAfterRefresh();
	}

	@Test
	public void testPluginChangedWhileFiltered() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> panel.openWithFilter("banana"));
		assertEquals(Arrays.asList("Banana off"), rows());

		// one which is shown, and one which only shows up again once the filter is cleared
		active.add(banana);
		change(banana, true);
		active.add(apple);
		change(apple, true);
		assertEquals(Arrays.asList("Banana on"), rows());
		assertSameAfterRefresh();

		SwingUtilities.invokeAndWait(() -> panel.openWithFilter(""));
		assertEquals(Arrays.asList("Cherry off", "Apple on", "Banana on"), rows());
	}

	@Test
	public void testCorrectsOtherSwitches() throws Exception
	{
		open();

		// a plugin which failed to start leaves its switch on until the next change
		SwingUtilities.invokeAndWait(() -> items().get(1).setPluginEnabled(true));
		assertEquals(Arrays.asList("Cherry off", "Apple on", "Banana off"), rows());

		active.add(banana);
		change(banana, true);
		assertEquals(Arrays.asList("Cherry off", "Apple off", "Banana on"), rows());
	}

	private void open() throws Exception
	{
		SwingUtilities.invokeAndWait(panel::onActivate);
	}

	private void change(Plugin plugin, boolean loaded) throws Exception
	{
		panel.onPluginChanged(new PluginChanged(plugin, loaded));
		SwingUtilities.invokeAndWait(() ->
		{
		});
	}

	private void assertSameAfterRefresh() throws Exception
	{
		List<String> before = rows();
		SwingUtilities.invokeAndWait(panel::refresh);
		assertEquals(rows(), before);
	}

	private List<String> rows() throws Exception
	{
		List<String> rows = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> items().forEach(item ->
			rows.add(item.getSearchableName() + (find(item, PluginToggleButton.class).get(0).isSelected() ? " on" : " off"))));
		return rows;
	}

	private List<PluginListItem> items()
	{
		return find(panel, PluginListItem.class);
	}

	private static <T extends Component> List<T> find(Container container, Class<T> type)
	{
		List<T> found = new ArrayList<>();
		for (Component component : container.getComponents())
		{
			if (type.isInstance(component))
			{
				found.add(type.cast(component));
			}
			else if (component instanceof Container)
			{
				found.addAll(find((Container) component, type));
			}
		}
		return found;
	}
}
