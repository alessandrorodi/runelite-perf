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
package net.runelite.client.plugins.xpglobes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.Instant;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.plugins.xptracker.XpTrackerService;
import perflab.sim.Reflect;
import perflab.sim.SimClient;
import perflab.sim.Stubs;
import perflab.workload.Workload;

/**
 * Draws XP globes the way the plugin does while training: an XP drop now and then, and the same
 * globes in the frames between. It is in this package because most of the plugin is package-private.
 */
public final class LabXpGlobes
{
	private static final Skill[] SKILLS = {Skill.ATTACK, Skill.HITPOINTS, Skill.MAGIC, Skill.SLAYER, Skill.FARMING};

	private LabXpGlobes()
	{
	}

	/**
	 * @param framesPerDrop how many steps a globe stays the same
	 * @param styled whether to go through other sizes and colors, and hover the globes
	 * @param corner whether the globes are at the bottom right of a 4K canvas, instead of the top of a 1080p one
	 */
	public static Workload globes(int count, int framesPerDrop, boolean styled, boolean corner, boolean gpu)
	{
		int width = corner ? 3840 : 1920;
		int height = corner ? 2160 : 1080;
		SimClient canvas = SimClient.create(width, height, gpu);
		MouseClient client = Stubs.create(MouseClient.class);
		Service service = Stubs.create(Service.class);
		Settings settings = new Settings();
		XpGlobesPlugin plugin = new XpGlobesPlugin();
		List<XpGlobe> globes = plugin.getXpGlobes();
		for (int i = 0; i < count; i++)
		{
			globes.add(new XpGlobe(SKILLS[i], 0, 50, Instant.EPOCH));
		}
		XpGlobesOverlay overlay = Reflect.construct(XpGlobesOverlay.class, client, plugin, settings, service,
			new SkillIconManager(), null);
		return step ->
		{
			int drop = step / framesPerDrop;
			for (int i = 0; i < count; i++)
			{
				globes.get(i).setCurrentXp(1000 + (drop * 137 + i * 1999) % 9000);
			}

			int x = corner ? width - count * 50 - 10 : 960 - count * 25;
			int y = corner ? height - 60 : 3;
			if (styled)
			{
				settings.style = drop;
				x = 40 + drop * 61 % 1000;
				y = drop * 13 % 200 - 20; // the first few are cut off by the edge
				client.mouse = drop % 3 == 0 ? new Point(-1, -1) : new Point(x + 25, y + 25);
			}

			overlay.getBounds().setLocation(x, y);
			Graphics2D graphics = canvas.canvas().createGraphics();
			graphics.setClip(0, 0, width, height);
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.translate(x, y);
			overlay.render(graphics);
			graphics.dispose();
			return canvas.canvas();
		};
	}

	private static final class Settings implements XpGlobesConfig
	{
		private int style;

		@Override
		public boolean enableTooltips()
		{
			return false;
		}

		@Override
		public int xpOrbSize()
		{
			return 40 + style % 5 * 7;
		}

		@Override
		public int progressArcStrokeWidth()
		{
			return 2 + style % 4;
		}

		@Override
		public boolean alignOrbsVertically()
		{
			return style % 7 == 3;
		}

		@Override
		public void setAlignOrbsVertically(Boolean alignOrbsVertically)
		{
		}

		@Override
		public boolean enableCustomArcColor()
		{
			return style % 2 == 1;
		}

		@Override
		public Color progressArcColor()
		{
			return new Color(255, 200, 0, 40 + style * 31 % 216);
		}
	}

	public abstract static class MouseClient implements Client
	{
		private Point mouse = new Point(-1, -1);

		@Override
		public Point getMouseCanvasPosition()
		{
			return mouse;
		}
	}

	public abstract static class Service implements XpTrackerService
	{
		@Override
		public int getStartGoalXp(Skill skill)
		{
			return 1000;
		}

		@Override
		public int getEndGoalXp(Skill skill)
		{
			return 10_000;
		}
	}
}
