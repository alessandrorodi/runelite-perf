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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Stroke;
import java.util.List;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;
import perflab.sim.Reflect;
import perflab.sim.SimClient;
import perflab.sim.SimModel;

/**
 * One synthetic client frame: events, projected tiles, model outlines and panels on one canvas.
 * It covers client-side Java work only. Game logic, scene upload and GPU time are absent, so it
 * shows how these parts compare with each other, not how long a real frame takes.
 */
public final class FrameWorkloads
{
	private FrameWorkloads()
	{
	}

	public static Workload frame(String scenario, int allocationKb)
	{
		switch (scenario)
		{
			case "idle":
				return frame(30, 0, 0, 2, 4, 1, allocationKb);
			case "crowd":
				return frame(60, 20, 60, 4, 6, 1, allocationKb);
			case "overlays":
				return frame(60, 200, 4, 25, 8, 1, allocationKb);
			case "camera":
				return frame(60, 100, 20, 4, 6, 24, allocationKb);
			default:
				throw new IllegalArgumentException(scenario);
		}
	}

	private static Workload frame(int plugins, int tiles, int outlined, int panels, int lines, int turn, int allocationKb)
	{
		SimClient client = SimClient.create(1920, 1080, true);
		WorldView wv = client.getTopLevelWorldView();
		Workload events = EventWorkloads.post(plugins, 0);
		LocalPoint[] points = SceneWorkloads.points(wv, tiles, 1);
		NPC[] npcs = SceneWorkloads.npcs(wv, outlined, 600);
		ModelOutlineRenderer renderer = Reflect.construct(ModelOutlineRenderer.class, client);
		List<PanelComponent> panelList = InterfaceWorkloads.panels(panels, lines);
		Color color = new Color(255, 200, 0, 200);
		Color fill = new Color(0, 0, 0, 50);
		Stroke stroke = new BasicStroke(2);
		InterfaceWorkloads.draw(client.canvas(), panelList);
		// Short-lived garbage from the rest of the client, of which a little survives each frame.
		byte[][] survivors = new byte[4096][];
		return step ->
		{
			for (int i = 0; i < allocationKb; i++)
			{
				survivors[(step * 7 + (i & 63)) & 4095] = new byte[1024];
			}
			client.view(step, turn);
			events.run(step);
			Graphics2D g = Canvas.graphics(client.canvas());
			for (LocalPoint p : points)
			{
				Polygon poly = Perspective.getCanvasTilePoly(client, p);
				if (poly != null)
				{
					OverlayUtil.renderPolygon(g, poly, color, fill, stroke);
				}
			}
			g.dispose();
			for (NPC npc : npcs)
			{
				((SimModel) npc.getModel()).animate(step);
				renderer.drawOutline(npc, 2, Color.CYAN, 0);
			}
			InterfaceWorkloads.update(panelList, step, panels);
			InterfaceWorkloads.draw(client.canvas(), panelList);
			return client.canvas();
		};
	}
}
