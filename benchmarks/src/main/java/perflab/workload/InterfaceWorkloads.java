/*
 * Copyright (c) 2026, runelite-perf contributors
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
package perflab.workload;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.QuantityFormatter;
import net.runelite.client.util.Text;
import net.runelite.client.util.WildcardMatcher;

public final class InterfaceWorkloads
{
	private static final Font FONT = font();

	private InterfaceWorkloads()
	{
	}

	private static Font font()
	{
		try (InputStream in = LineComponent.class.getResourceAsStream("/net/runelite/client/ui/runescape.ttf"))
		{
			return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(Font.PLAIN, 16);
		}
		catch (Exception e)
		{
			throw new IllegalStateException(e);
		}
	}

	static List<PanelComponent> panels(int panels, int lines)
	{
		List<PanelComponent> out = new ArrayList<>();
		for (int p = 0; p < panels; p++)
		{
			PanelComponent panel = new PanelComponent();
			panel.setPreferredLocation(new Point(10 + p % 10 * 140, 10 + p / 10 * 200));
			for (int l = 0; l < lines; l++)
			{
				panel.getChildren().add(LineComponent.builder()
					.left(l % 5 == 4 ? "A longer label that has to wrap" : "Label " + l)
					.right(l % 3 == 0 ? "<col=00ff00>" + l * 37 : Integer.toString(l * 37))
					.rightColor(Color.ORANGE)
					.build());
			}
			out.add(panel);
		}
		return out;
	}

	static void draw(BufferedImage image, List<PanelComponent> panels)
	{
		Graphics2D g = image.createGraphics();
		g.setFont(FONT);
		for (PanelComponent panel : panels)
		{
			panel.render(g);
		}
		g.dispose();
	}

	/**
	 * Render information panels whose content did not change since the last frame.
	 */
	public static Workload staticPanels(int panels, int lines)
	{
		BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB);
		List<PanelComponent> all = panels(panels, lines);
		draw(image, all); // the first render only measures the children
		return step ->
		{
			draw(image, all);
			return image;
		};
	}

	/**
	 * Render information panels the way OverlayRenderer does: antialiased, once per frame, onto the
	 * premultiplied interface layer the GPU plugin clears each frame, or onto an opaque software-rendered scene.
	 */
	public static Workload overlayPanels(int panels, int lines, boolean gpu)
	{
		BufferedImage image = new BufferedImage(1920, 1080, gpu ? BufferedImage.TYPE_INT_ARGB_PRE : BufferedImage.TYPE_INT_RGB);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		if (!gpu)
		{
			Random random = new Random(1);
			for (int i = 0; i < pixels.length; i++)
			{
				pixels[i] = random.nextInt() & 0xffffff;
			}
		}
		int[] background = pixels.clone();
		List<PanelComponent> all = panels(panels, lines);
		draw(image, all); // the first render only measures the children
		int rows = Math.min(1080, (10 + (panels + 9) / 10 * 200)) * 1920;
		return step ->
		{
			System.arraycopy(background, 0, pixels, 0, rows);
			Graphics2D g = Canvas.graphics(image);
			g.setFont(FONT);
			for (PanelComponent panel : all)
			{
				panel.render(g);
			}
			g.dispose();
			return image;
		};
	}

	/**
	 * Strip markup from names and check them against a highlight list, as NPC highlighting does.
	 */
	public static Workload nameMatching(int names, int patterns)
	{
		String[] raw = new String[names];
		String[] patternList = new String[patterns];
		for (int i = 0; i < names; i++)
		{
			raw[i] = "<col=ffff00>Cave\u00a0creature " + i % 40 + "</col>";
		}
		for (int i = 0; i < patterns; i++)
		{
			patternList[i] = i % 2 == 0 ? "cave creature " + i * 3 : "*warden " + i + "*";
		}
		return step ->
		{
			int hits = 0;
			for (String s : raw)
			{
				String name = Text.standardize(s);
				for (String p : patternList)
				{
					if (WildcardMatcher.matches(p, name))
					{
						hits++;
						break;
					}
				}
			}
			return hits;
		};
	}

	public static Workload quantities(int count)
	{
		Random rnd = new Random(4);
		int[] values = rnd.ints(count, 0, Integer.MAX_VALUE).map(v -> v >> v % 24).toArray();
		return step ->
		{
			StringBuilder sb = new StringBuilder();
			for (int v : values)
			{
				sb.append(QuantityFormatter.quantityToStackSize(v)).append(QuantityFormatter.formatNumber(v))
					.append(QuantityFormatter.quantityToRSDecimalStack(v, true));
			}
			return sb.toString();
		};
	}

	public static Workload itemLookups(int count)
	{
		int[] ids = new Random(6).ints(count, 0, 30000).toArray();
		return step ->
		{
			int sum = 0;
			for (int id : ids)
			{
				sum = sum * 31 + ItemVariationMapping.map(id);
			}
			return sum;
		};
	}

	/**
	 * Outline an item icon, which inventory tagging does for every tagged item.
	 */
	public static Workload iconOutline(int size)
	{
		BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = icon.createGraphics();
		g.setColor(new Color(120, 80, 40));
		g.fillOval(size / 6, size / 6, size * 2 / 3, size * 2 / 3);
		g.dispose();
		return step -> ImageUtil.outlineImage(icon, Color.RED, true);
	}
}
