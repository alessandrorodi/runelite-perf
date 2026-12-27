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
package net.runelite.client.plugins.skillcalculator;

import java.awt.image.BufferedImage;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import org.junit.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SkillCalculatorPanelTest
{
	@Test
	public void testBuiltWhenOpened() throws Exception
	{
		SkillIconManager iconManager = mock(SkillIconManager.class);
		when(iconManager.getSkillImage(any(), anyBoolean())).thenReturn(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB));

		SwingUtilities.invokeAndWait(() ->
		{
			UICalculatorInputArea input = new UICalculatorInputArea();
			SkillCalculatorPanel panel = new SkillCalculatorPanel(
				() -> new SkillCalculator(mock(Client.class), mock(ClientThread.class), input, mock(SpriteManager.class), mock(ItemManager.class)),
				iconManager,
				() -> input);
			assertEquals(0, panel.getComponentCount());

			// changing worlds before it is opened has nothing to reload
			panel.reloadCurrentCalculator();
			assertEquals(0, panel.getComponentCount());

			panel.onActivate();
			assertEquals(3, panel.getComponentCount());

			Object[] components = panel.getComponents();
			panel.onDeactivate();
			panel.onActivate();
			assertArrayEquals(components, panel.getComponents());
		});
	}
}
