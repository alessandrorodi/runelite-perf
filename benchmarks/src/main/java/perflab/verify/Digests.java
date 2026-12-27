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
package perflab.verify;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import perflab.workload.EventWorkloads;
import perflab.workload.FrameWorkloads;
import perflab.workload.InterfaceWorkloads;
import perflab.workload.SceneWorkloads;
import perflab.workload.Workload;

/**
 * Prints one hash per workload over many steps. Two refs are equivalent on these workloads when
 * the hashes match, down to every pixel and every shape vertex.
 */
public final class Digests
{
	private static final int STEPS = 48;

	private Digests()
	{
	}

	public static void main(String[] args) throws Throwable
	{
		Map<String, Workload> all = new LinkedHashMap<>();
		all.put("event-post", EventWorkloads.post(50, 0));
		all.put("event-post-throwing", EventWorkloads.post(50, 5));
		all.put("event-toggle", EventWorkloads.toggle(50));
		all.put("event-register-all", EventWorkloads.registerAll(50));
		all.put("scheduler-tick", EventWorkloads.schedulerTick(20));
		all.put("client-thread", EventWorkloads.clientThread(101));
		all.put("render-callbacks", EventWorkloads.renderCallbacks(4, 100));
		all.put("tile-polys", SceneWorkloads.tilePolys(500));
		all.put("tile-overlay", SceneWorkloads.tileOverlay(100));
		all.put("tile-markers-still", SceneWorkloads.tileMarkers(100, false));
		all.put("tile-markers-moving", SceneWorkloads.tileMarkers(100, true));
		all.put("clickboxes-small", SceneWorkloads.clickboxes(20, 200));
		all.put("clickboxes-large", SceneWorkloads.clickboxes(4, 3000));
		all.put("outlines-direct", SceneWorkloads.outlines(20, 600, 2, 0));
		all.put("outlines-feathered", SceneWorkloads.outlines(20, 600, 6, 4));
		all.put("outlines-wide", SceneWorkloads.outlines(5, 600, 20, 0));
		all.put("pathing", SceneWorkloads.pathing(200));
		all.put("static-panels", InterfaceWorkloads.staticPanels(20, 8));
		all.put("overlay-panels-gpu", InterfaceWorkloads.overlayPanels(4, 6, true));
		all.put("overlay-panels-software", InterfaceWorkloads.overlayPanels(4, 6, false));
		all.put("name-matching", InterfaceWorkloads.nameMatching(100, 20));
		all.put("quantities", InterfaceWorkloads.quantities(2000));
		all.put("item-lookups", InterfaceWorkloads.itemLookups(20000));
		all.put("icon-outline", InterfaceWorkloads.iconOutline(36));
		for (String scenario : new String[]{"idle", "crowd", "overlays", "camera"})
		{
			all.put("frame-" + scenario, FrameWorkloads.frame(scenario, 0));
		}
		for (Map.Entry<String, Workload> e : all.entrySet())
		{
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			for (int step = 0; step < STEPS; step++)
			{
				// large strides, so the camera sees the scene from every side
				update(digest, e.getValue().run(step * 41));
			}
			StringBuilder hex = new StringBuilder();
			for (byte b : digest.digest())
			{
				hex.append(String.format("%02x", b));
			}
			System.out.println(e.getKey() + " " + hex);
		}
	}

	private static void update(MessageDigest digest, Object value)
	{
		if (value instanceof BufferedImage)
		{
			BufferedImage image = (BufferedImage) value;
			int[] pixels = image.getRaster().getDataBuffer() instanceof DataBufferInt
				? ((DataBufferInt) image.getRaster().getDataBuffer()).getData()
				: image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
			ByteBuffer bytes = ByteBuffer.allocate(pixels.length * 4 + 8);
			bytes.putInt(image.getWidth()).putInt(image.getHeight()).asIntBuffer().put(pixels);
			digest.update(bytes.array());
			Graphics2D g = image.createGraphics();
			g.setComposite(AlphaComposite.Clear);
			g.fillRect(0, 0, image.getWidth(), image.getHeight());
			g.dispose();
		}
		else if (value instanceof Shape[])
		{
			ByteBuffer bytes = ByteBuffer.allocate(28);
			double[] c = new double[6];
			for (Shape shape : (Shape[]) value)
			{
				if (shape == null)
				{
					digest.update((byte) 1);
					continue;
				}
				for (PathIterator it = shape.getPathIterator(null); !it.isDone(); it.next())
				{
					bytes.clear();
					bytes.putInt(it.currentSegment(c)).putDouble(c[0]).putDouble(c[1]);
					digest.update(bytes.array());
				}
			}
		}
		else
		{
			digest.update(String.valueOf(value).getBytes(StandardCharsets.UTF_8));
		}
	}
}
