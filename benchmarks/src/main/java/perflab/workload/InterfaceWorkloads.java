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
package perflab.workload;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.ui.overlay.components.ComponentOrientation;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.TextComponent;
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
		Graphics2D g = Canvas.graphics(image);
		g.setFont(FONT);
		for (PanelComponent panel : panels)
		{
			panel.render(g);
		}
		g.dispose();
	}

	/**
	 * Change one line of text in each of the first {@code changes} panels, as timers and counters do.
	 */
	static void update(List<PanelComponent> panels, int step, int changes)
	{
		for (int i = 0; i < changes; i++)
		{
			PanelComponent panel = panels.get(i);
			LineComponent line = (LineComponent) panel.getChildren().get(step % panel.getChildren().size());
			line.setRight(Integer.toString(step * 7 + i));
		}
	}

	/**
	 * Render information panels the way OverlayRenderer does: antialiased, once per frame, onto the
	 * premultiplied interface layer the GPU plugin clears each frame, or onto an opaque
	 * software-rendered scene. {@code changes} panels got new text since the last frame.
	 */
	public static Workload overlayPanels(int panels, int lines, int changes, boolean gpu)
	{
		BufferedImage image = new BufferedImage(1920, 1080, gpu ? BufferedImage.TYPE_INT_ARGB_PRE : BufferedImage.TYPE_INT_RGB);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		if (!gpu)
		{
			Random rnd = new Random(1);
			for (int i = 0; i < pixels.length; i++)
			{
				pixels[i] = rnd.nextInt() & 0xffffff;
			}
		}
		int[] background = pixels.clone();
		List<PanelComponent> all = panels(panels, lines);
		draw(image, all); // the first render only measures the children
		// restore only the rows panels touch, to keep the copy small next to the drawing
		int rows = Math.min(1080, 10 + (panels + 9) / 10 * 200) * 1920;
		return step ->
		{
			System.arraycopy(background, 0, pixels, 0, rows);
			update(all, step, changes);
			draw(image, all);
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
			long hits = 0;
			for (String s : raw)
			{
				String name = Text.standardize(s);
				hits *= 31;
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

	/**
	 * Every pattern against every text, including the case, line breaks and symbols that name matching never sees.
	 */
	public static Workload wildcards()
	{
		String[] patterns = {"", "*", "Goblin", "GOBLIN*", "*lIn", "g*N", "*b*i*", "**", "caf\u00c9", "a.c", "(x)*", "a$1\\*"};
		String[] texts = {"", "goblin", "Goblin", "GOBLIN CHIEF", "hobgoblin", "caf\u00e9", "CAF\u00c9", "abc", "a.c", "(X) y",
			"a$1\\b", "gob\nlin", "g\u2028n", "bib"};
		return step ->
		{
			String text = texts[step % texts.length] + (step % 3 == 0 ? "" : texts[step / 3 % texts.length]);
			StringBuilder out = new StringBuilder();
			for (String pattern : patterns)
			{
				out.append(WildcardMatcher.matches(pattern, text) ? '1' : '0');
			}
			return out.toString();
		};
	}

	public static Workload quantities(int count)
	{
		Random rnd = new Random(4);
		int[] values = rnd.ints(count).map(v -> v >> (v & 0xffff) % 24).toArray();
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
	 * The variations of each item. The steps of the verifier cover every item between them.
	 */
	public static Workload itemVariations()
	{
		return step ->
		{
			StringBuilder out = new StringBuilder();
			for (int id = step * 17; id < step * 17 + 700; id++)
			{
				out.append(ItemVariationMapping.getVariations(id));
			}
			return out.toString();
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

	/**
	 * Restyle one panel in every way a plugin can between frames.
	 */
	public static Workload panelStyles()
	{
		BufferedImage image = new BufferedImage(600, 400, BufferedImage.TYPE_INT_ARGB);
		LineComponent line = LineComponent.builder().left("Left <col=ff0000>red").right("Right").build();
		LineComponent other = LineComponent.builder().left("Second line").right("2").build();
		TextComponent outlined = new TextComponent();
		PanelComponent panel = new PanelComponent();
		panel.getChildren().add(line);
		panel.getChildren().add(other);
		Color[] colors = {Color.WHITE, Color.RED, Color.GREEN};
		return step ->
		{
			line.setLeft("Left <col=ff" + (10 + step % 80) + "00>text " + step % 7);
			line.setLeftColor(colors[step % 3]);
			line.setRightColor(colors[(step + 1) % 3]);
			line.setRightFont(step % 2 == 0 ? null : FONT.deriveFont(24f));
			panel.setPreferredSize(new Dimension(90 + step % 5 * 30, 0));
			panel.setPreferredLocation(new Point(step % 11, step % 13));
			panel.setBackgroundColor(new Color(step % 200, 40, 40, 120));
			panel.setOrientation(step % 4 == 0 ? ComponentOrientation.HORIZONTAL : ComponentOrientation.VERTICAL);
			panel.setGap(new Point(step % 3, step % 4));
			Arrays.fill(((DataBufferInt) image.getRaster().getDataBuffer()).getData(), 0);
			draw(image, Collections.singletonList(panel));
			Graphics2D g = image.createGraphics();
			g.setFont(FONT);
			outlined.setText("Outlined " + step);
			outlined.setOutline(step % 2 == 0);
			outlined.setPosition(300, 100 + step % 50);
			outlined.render(g);
			g.dispose();
			return image;
		};
	}

	/**
	 * Remove the tags from the options and targets of a menu, as the menu entry swapper does in each
	 * client tick. Options have no tags, and targets have one or more.
	 */
	public static Workload menuTags(int entries)
	{
		String[] options = {"Walk here", "Attack", "Talk-to", "Examine", "Take", "Follow", "Trade with", "Use"};
		String[] targets = new String[512];
		for (int i = 0; i < targets.length; i++)
		{
			targets[i] = i % 8 == 0 ? "" : i % 3 == 0
				? "<col=ffffff><img=2>Player " + i + "<col=ff00>  (level-" + i % 126 + ")"
				: "<col=ffff00>Goblin " + i;
		}
		return step ->
		{
			String[] text = new String[entries * 2];
			for (int i = 0; i < entries; i++)
			{
				int id = step * 7 + i;
				text[i * 2] = Text.removeTags(options[id % options.length]);
				text[i * 2 + 1] = Text.removeTags(targets[id % targets.length]);
			}
			return text;
		};
	}

	/**
	 * The other text helpers, over names with markup, escapes and unusual characters.
	 */
	public static Workload textFunctions()
	{
		String[] in = {"", "Plain", "<col=ff0000>Red</col> name", "a<lt>b<gt>c", "<img=3>Iron\u00a0Man", "under_score name",
			"A<br>B", "caf\u00e9 \u2603", "<u>x</u><str>y</str>", "a, b ,,c"};
		return step ->
		{
			String s = in[step % in.length];
			return String.join("|", Text.removeTags(s), Text.removeFormattingTags(s), Text.unescapeJagex(s), Text.escapeJagex(s),
				Text.standardize(s), Text.toJagexName(s), Text.sanitize(s), Text.sanitizeMultilineText(s),
				Text.fromCSV(s).toString(), Text.toCSV(Text.fromCSV(s)));
		};
	}

	/**
	 * Every image helper on one small translucent picture.
	 */
	public static Workload imageFunctions()
	{
		BufferedImage in = new BufferedImage(20, 14, BufferedImage.TYPE_INT_ARGB);
		Random rnd = new Random(8);
		for (int i = 0; i < 20 * 14; i++)
		{
			in.setRGB(i % 20, i / 20, i % 20 < 3 ? 0 : rnd.nextInt());
		}
		return step ->
		{
			switch (step % 10)
			{
				case 0:
					return ImageUtil.resizeImage(in, 33, 21);
				case 1:
					return ImageUtil.resizeCanvas(in, 30, 10);
				case 2:
					return ImageUtil.flipImage(in, true, step % 4 < 2);
				case 3:
					return ImageUtil.recolorImage(in, new Color(step % 256, 20, 200));
				case 4:
					return ImageUtil.luminanceOffset(in, step % 90 - 40);
				case 5:
					return ImageUtil.luminanceScale(in, 0.7f);
				case 6:
					return ImageUtil.alphaOffset(in, -30);
				case 7:
					return ImageUtil.fillImage(in, Color.PINK);
				case 8:
					return ImageUtil.rotateImage(in, 0.4);
				default:
					return ImageUtil.outlineImage(in, Color.BLUE, false);
			}
		};
	}
}
