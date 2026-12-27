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
package net.runelite.client.plugins.inventorytags;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class InventoryTagsOverlayTest
{
	private static final int ITEMS = 100;

	@Mock
	private ItemManager itemManager;
	@Mock
	private InventoryTagsPlugin plugin;
	@Mock
	private InventoryTagsConfig config;

	@Test
	public void testTagsAndFillsAreKeptBetweenFrames() throws ReflectiveOperationException
	{
		when(config.showTagFill()).thenReturn(true);
		when(config.fillOpacity()).thenReturn(50);
		final Tag tag = new Tag();
		tag.color = Color.RED;
		final AsyncBufferedImage icon = new AsyncBufferedImage(null, 36, 32, BufferedImage.TYPE_INT_ARGB);
		for (int id = 0; id < ITEMS; ++id)
		{
			when(plugin.getTag(id)).thenReturn(tag);
			when(itemManager.getImage(id, 1, false)).thenReturn(icon);
		}

		final var constructor = InventoryTagsOverlay.class.getDeclaredConstructor(
			ItemManager.class, InventoryTagsPlugin.class, InventoryTagsConfig.class);
		constructor.setAccessible(true);
		final InventoryTagsOverlay overlay = constructor.newInstance(itemManager, plugin, config);
		for (int frame = 1; frame <= 3; ++frame)
		{
			drawAll(overlay);
		}
		verifyLookups(1);

		overlay.invalidateCache();
		drawAll(overlay);
		verifyLookups(2);
	}

	private void drawAll(InventoryTagsOverlay overlay)
	{
		final Graphics2D graphics = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB).createGraphics();
		for (int id = 0; id < ITEMS; ++id)
		{
			final WidgetItem item = mock(WidgetItem.class);
			when(item.getId()).thenReturn(id);
			when(item.getQuantity()).thenReturn(1);
			when(item.getCanvasBounds()).thenReturn(new Rectangle(0, 0, 36, 32));
			overlay.renderItemOverlay(graphics, id, item);
		}
		graphics.dispose();
	}

	private void verifyLookups(int times)
	{
		for (int id = 0; id < ITEMS; ++id)
		{
			verify(plugin, times(times)).getTag(id);
			verify(itemManager, times(times)).getImage(id, 1, false);
		}
	}
}
