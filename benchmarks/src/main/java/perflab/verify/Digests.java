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
package perflab.verify;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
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
	private static final Pattern IDENTITY = Pattern.compile("[\\w;]@[0-9a-f]{5,8}\\b");

	private Digests()
	{
	}

	public static void main(String[] args)
	{
		try
		{
			printAll();
			System.out.flush();
			System.exit(0); // the client's executors would keep the JVM alive
		}
		catch (Throwable t)
		{
			t.printStackTrace();
			System.exit(1);
		}
	}

	private static void printAll() throws Throwable
	{
		Map<String, Workload> all = new LinkedHashMap<>();
		all.put("event-post", EventWorkloads.post(50, 0));
		all.put("event-post-throwing", EventWorkloads.post(50, 5));
		all.put("event-toggle", EventWorkloads.toggle(50));
		all.put("event-register-all", EventWorkloads.registerAll(50));
		all.put("event-lifecycle", EventWorkloads.lifecycle());
		all.put("scheduler", EventWorkloads.schedulerTick(20, 5));
		all.put("client-thread", EventWorkloads.clientThread(101));
		all.put("client-thread-paths", EventWorkloads.clientThreadPaths());
		all.put("render-callbacks", EventWorkloads.renderCallbacks(4, 100));
		all.put("scene-callbacks", EventWorkloads.sceneCallbacks());
		all.put("tile-overlay", SceneWorkloads.tileOverlay(100));
		all.put("tile-markers-still", SceneWorkloads.tileMarkers(100, false));
		all.put("tile-markers-moving", SceneWorkloads.tileMarkers(100, true));
		all.put("pathing", SceneWorkloads.pathing(200));
		all.put("line-of-sight", SceneWorkloads.lineOfSight(200));
		all.put("outlines-direct", SceneWorkloads.outlines(20, 600, 2, 0));
		all.put("outlines-feathered", SceneWorkloads.outlines(20, 600, 6, 4));
		all.put("outlines-wide", SceneWorkloads.outlines(5, 600, 20, 0));
		for (boolean gpu : new boolean[]{true, false})
		{
			String mode = gpu ? "gpu" : "cpu";
			all.put("polygon-styles-" + mode, SceneWorkloads.polygonStyles(gpu));
			all.put("panels-" + mode, InterfaceWorkloads.overlayPanels(20, 8, 6, gpu));
			all.put("tile-polys-" + mode, SceneWorkloads.tilePolys(500, gpu));
			all.put("labels-" + mode, SceneWorkloads.labelPositions(100, gpu));
			all.put("hulls-small-" + mode, SceneWorkloads.hulls(50, 60, gpu));
			all.put("hulls-large-" + mode, SceneWorkloads.hulls(20, 3000, gpu));
			all.put("clickboxes-small-" + mode, SceneWorkloads.clickboxes(20, 200, gpu));
			all.put("clickboxes-large-" + mode, SceneWorkloads.clickboxes(4, 3000, gpu));
		}
		for (String kind : new String[]{"hull", "clickbox", "tile"})
		{
			all.put("highlights-" + kind, SceneWorkloads.highlights(20, 600, kind, 1));
			all.put("highlights-still-" + kind, SceneWorkloads.highlights(20, 600, kind, 4));
		}
		all.put("panel-styles", InterfaceWorkloads.panelStyles());
		all.put("name-matching", InterfaceWorkloads.nameMatching(100, 20));
		all.put("wildcards", InterfaceWorkloads.wildcards());
		all.put("text-functions", InterfaceWorkloads.textFunctions());
		Workload menuTags = InterfaceWorkloads.menuTags(100);
		all.put("menu-tags", step -> String.join("|", (String[]) menuTags.run(step)));
		all.put("quantities", InterfaceWorkloads.quantities(2000));
		all.put("item-lookups", InterfaceWorkloads.itemLookups(20000));
		all.put("item-variations", InterfaceWorkloads.itemVariations());
		all.put("icon-outline", InterfaceWorkloads.iconOutline(36));
		all.put("image-functions", InterfaceWorkloads.imageFunctions());
		for (String scenario : new String[]{"idle", "crowd", "overlays", "camera"})
		{
			all.put("frame-" + scenario, FrameWorkloads.frame(scenario, 0));
		}
		try
		{
			Class<?> client = Class.forName("perflab.workload.ClientWorkloads");
			client.getMethod("addTo", Map.class).invoke(null, all);
		}
		catch (ClassNotFoundException e)
		{
			// this slice does not include the full client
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
			// opaque images have an unused byte in each pixel, which Java2D fills inconsistently
			int[] pixels = image.getType() != BufferedImage.TYPE_INT_RGB && image.getRaster().getDataBuffer() instanceof DataBufferInt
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
		else if (value instanceof IntBuffer[])
		{
			for (IntBuffer buffer : (IntBuffer[]) value)
			{
				ByteBuffer bytes = ByteBuffer.allocate(buffer.position() * 4 + 4);
				bytes.putInt(buffer.position()).asIntBuffer().put((IntBuffer) buffer.duplicate().flip());
				digest.update(bytes.array());
			}
		}
		else
		{
			String text = String.valueOf(value);
			if (IDENTITY.matcher(text).find())
			{
				throw new IllegalStateException("output contains an object identity, which differs between JVMs: " + text);
			}
			digest.update(text.getBytes(StandardCharsets.UTF_8));
		}
	}
}
