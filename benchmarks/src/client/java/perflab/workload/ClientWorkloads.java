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

import com.google.common.reflect.ClassPath;
import com.google.inject.Injector;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.runelite.api.Projection;
import net.runelite.api.events.BeforeRender;
import net.runelite.client.RuneLite;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import net.runelite.client.config.ProfileManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.gpu.LabUploader;
import net.runelite.client.plugins.xpglobes.LabXpGlobes;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayRenderer;
import net.runelite.client.ui.overlay.components.LineComponent;
import perflab.sim.Reflect;
import perflab.sim.SimClient;
import perflab.sim.SimGpuModel;

/**
 * Workloads that need the whole client on the classpath.
 */
public final class ClientWorkloads
{
	private ClientWorkloads()
	{
	}

	/**
	 * Called reflectively by the verifier when this slice is built.
	 */
	public static void addTo(Map<String, Workload> all) throws Throwable
	{
		all.put("overlay-renderer", overlays(40, 0));
		all.put("overlay-renderer-state", overlays(40, 0, 6));
		all.put("overlay-renderer-throwing", overlays(40, 5));
		Workload reads = configReads(512, true);
		all.put("config-reads", step -> describe(reads.run(step)));
		for (String mode : new String[]{"temp", "sorted", "priority"})
		{
			all.put("model-upload-" + mode, modelUpload(24, 500, 0.2, mode));
			all.put("model-upload-large-" + mode, modelUpload(4, 3000, 0, mode));
		}
		all.put("actor-upload", actorUpload(20, 1000, 3, 0));
		all.put("actor-upload-crowd", actorUpload(150, 1000, 3, 0));
		all.put("world-map", PluginWorkloads.worldMap(1600));
		all.put("world-map-state", PluginWorkloads.worldMap(1600, true));
		for (boolean gpu : new boolean[]{true, false})
		{
			// the verifier takes strides of 41 steps, so each globe is drawn about 4 times
			all.put("xp-globes-" + (gpu ? "gpu" : "cpu"), LabXpGlobes.globes(4, 160, false, false, gpu));
			all.put("xp-globes-styles-" + (gpu ? "gpu" : "cpu"), LabXpGlobes.globes(4, 160, true, false, gpu));
			all.put("xp-globes-corner-" + (gpu ? "gpu" : "cpu"), LabXpGlobes.globes(4, 160, false, true, gpu));
		}
		all.put("startup", step ->
		{
			if (step > 0)
			{
				return "";
			}
			Startup startup = new Startup();
			startup.createInjector();
			startup.loadCorePlugins();
			startup.loadExternalPlugins(20);
			startup.configureAndRegister();
			return startup.state();
		});
		// last, because it saves settings that a later workload in this JVM would load
		all.put("config-writes", configWrites());
		all.put("config-profiles", configProfiles());
	}

	/**
	 * Render a frame of overlays through the real renderer. Half draw nothing, a quarter are text
	 * panels that stack in screen corners, and a quarter draw a small shape at a fixed place.
	 */
	public static Workload overlays(int count, int throwing) throws ReflectiveOperationException
	{
		return overlays(count, throwing, 0);
	}

	/**
	 * @param messy how many overlays leave every part of the graphics state changed
	 */
	private static Workload overlays(int count, int throwing, int messy) throws ReflectiveOperationException
	{
		SimClient client = SimClient.create(1920, 1080, true);
		Injector injector = Startup.injector(client);
		ConfigManager config = injector.getInstance(ConfigManager.class);
		config.load();
		OverlayManager manager = injector.getInstance(OverlayManager.class);
		EventBus bus = injector.getInstance(EventBus.class);
		OverlayRenderer renderer = Reflect.construct(OverlayRenderer.class, client, manager,
			injector.getInstance(RuneLiteConfig.class), injector.getInstance(MouseManager.class),
			injector.getInstance(KeyManager.class), null, bus, null,
			injector.getInstance(Class.forName("net.runelite.client.ui.overlay.SnapCorners")));
		for (int i = 0; i < count + throwing; i++)
		{
			manager.add(i >= count ? new BrokenOverlay() : i % 2 == 0 ? new IdleOverlay()
				: i % 4 == 1 ? new TextOverlay(i) : new ShapeOverlay(i));
		}
		for (int i = 0; i < messy; i++)
		{
			manager.add(new MessyOverlay(i));
		}
		BeforeRender beforeRender = new BeforeRender();
		return step ->
		{
			TextOverlay.step = step;
			bus.post(beforeRender);
			Graphics2D g = client.canvas().createGraphics();
			renderer.renderOverlayLayer(g, OverlayLayer.ABOVE_SCENE);
			renderer.renderOverlayLayer(g, OverlayLayer.UNDER_WIDGETS);
			g.dispose();
			return client.canvas();
		};
	}

	/**
	 * Read {@code count} different settings through their config interfaces, as overlays and event
	 * handlers do. If {@code changing}, an unrelated setting changes before every pass.
	 */
	public static Workload configReads(int count, boolean changing) throws Throwable
	{
		Injector injector = Startup.injector(SimClient.create(1, 1, true));
		RuneLite.setInjector(injector);
		ConfigManager manager = injector.getInstance(ConfigManager.class);
		manager.load();
		List<Supplier<Object>> all = settings(manager);
		if (all.size() < count)
		{
			throw new IllegalArgumentException("the client only has " + all.size() + " readable settings");
		}
		Collections.shuffle(all, new Random(11));
		@SuppressWarnings("unchecked")
		Supplier<Object>[] reads = all.subList(0, count).toArray(new Supplier[0]);
		return step ->
		{
			if (changing)
			{
				manager.setConfiguration("perflab", "unrelated", step);
			}
			Object[] out = new Object[count];
			for (int i = 0; i < count; i++)
			{
				out[i] = reads[i].get();
			}
			return out;
		};
	}

	/**
	 * Write a setting, then read it back through its interface. Catches a cache that goes stale.
	 */
	public static Workload configWrites()
	{
		Injector injector = Startup.injector(SimClient.create(1, 1, true));
		ConfigManager manager = injector.getInstance(ConfigManager.class);
		manager.load();
		RuneLiteConfig config = injector.getInstance(RuneLiteConfig.class);
		return step ->
		{
			String before = config.overlayBackgroundColor() + " " + config.lockWindowSize();
			manager.setConfiguration(RuneLiteConfig.GROUP_NAME, "overlayBackgroundColor", new Color(step % 256, 1, 2, 3));
			config.lockWindowSize();
			manager.setConfiguration(RuneLiteConfig.GROUP_NAME, "lockWindowSize", step % 2 == 0);
			String after = config.overlayBackgroundColor() + " " + config.lockWindowSize();
			manager.unsetConfiguration(RuneLiteConfig.GROUP_NAME, "overlayBackgroundColor");
			return before + after + config.overlayBackgroundColor();
		};
	}

	/**
	 * Switch between two profiles, reading a setting on both sides of every switch.
	 */
	public static Workload configProfiles()
	{
		Injector injector = Startup.injector(SimClient.create(1, 1, true));
		ConfigManager manager = injector.getInstance(ConfigManager.class);
		manager.load();
		RuneLiteConfig config = injector.getInstance(RuneLiteConfig.class);
		ConfigProfile[] profiles = {manager.getProfile(), null};
		try (ProfileManager.Lock lock = injector.getInstance(ProfileManager.class).lock())
		{
			profiles[1] = lock.createProfile("perflab second");
		}
		int[] current = {0};
		return step ->
		{
			manager.setConfiguration(RuneLiteConfig.GROUP_NAME, "overlayBackgroundColor", new Color(step % 256, 1, 2, 3));
			String before = String.valueOf(config.overlayBackgroundColor());
			current[0] ^= 1;
			manager.switchProfile(profiles[current[0]]);
			return before + config.overlayBackgroundColor();
		};
	}

	/**
	 * One reader per setting of every public config interface in the client, sorted by name. Each is
	 * compiled to the interface call a plugin would make.
	 */
	@SuppressWarnings("unchecked")
	private static List<Supplier<Object>> settings(ConfigManager manager) throws Throwable
	{
		MethodHandles.Lookup lookup = MethodHandles.lookup();
		Map<String, Supplier<Object>> out = new TreeMap<>();
		for (ClassPath.ClassInfo info : ClassPath.from(ClientWorkloads.class.getClassLoader())
			.getTopLevelClassesRecursive("net.runelite.client"))
		{
			if (!info.getName().endsWith("Config"))
			{
				continue;
			}
			Class<?> type = info.load();
			if (!type.isInterface() || !Modifier.isPublic(type.getModifiers()) || !type.isAnnotationPresent(ConfigGroup.class))
			{
				continue;
			}
			Config config = manager.getConfig(type.asSubclass(Config.class));
			manager.setDefaultConfiguration(config, false);
			for (Method m : type.getDeclaredMethods())
			{
				if (m.getParameterCount() > 0 || !m.isAnnotationPresent(ConfigItem.class))
				{
					continue;
				}
				Class<?> boxed = MethodType.methodType(m.getReturnType()).wrap().returnType();
				out.put(type.getName() + "." + m.getName(), (Supplier<Object>) LambdaMetafactory.metafactory(lookup, "get",
					MethodType.methodType(Supplier.class, type), MethodType.methodType(Object.class),
					lookup.unreflect(m), MethodType.methodType(boxed)).getTarget().invoke(config));
			}
		}
		return new ArrayList<>(out.values());
	}

	/**
	 * Fill GPU vertex buffers from models that move every frame. The buffers are ordinary memory
	 * here, while the client writes to memory mapped from the driver.
	 *
	 * @param mode temp, sorted or priority: no face sorting, by depth, or by depth and draw order
	 */
	public static Workload modelUpload(int models, int faces, double textured, String mode)
	{
		LabUploader uploader = new LabUploader();
		SimGpuModel[] all = new SimGpuModel[models];
		int[][] at = new int[models][];
		Random rnd = new Random(12);
		int total = 0;
		for (int i = 0; i < models; i++)
		{
			all[i] = SimGpuModel.create(faces, textured, i);
			at[i] = new int[]{rnd.nextInt(2048), 4000 + rnd.nextInt(4800), 4000 + rnd.nextInt(4800)};
			total += all[i].getFaceCount();
		}
		int bytesPerFace = 3 * 32; // vertices are 24 bytes upstream, with room for a candidate to grow
		IntBuffer opaque = ByteBuffer.allocateDirect(total * bytesPerFace).order(ByteOrder.nativeOrder()).asIntBuffer();
		IntBuffer alpha = ByteBuffer.allocateDirect(total * bytesPerFace).order(ByteOrder.nativeOrder()).asIntBuffer();
		IntBuffer[] out = {opaque, alpha};
		int[] camera = {6400, -800, 6400};
		return step ->
		{
			opaque.clear();
			alpha.clear();
			Projection projection = new View(camera, 0.5, step * 0.1);
			for (int i = 0; i < models; i++)
			{
				SimGpuModel model = all[i];
				model.animate(step);
				int orientation = at[i][0] + step * 16 & 2047;
				if (mode.equals("temp"))
				{
					uploader.temp(model, orientation, at[i][1], 0, at[i][2], camera, opaque);
				}
				else
				{
					uploader.sorted(projection, model, orientation, at[i][1], 0, at[i][2], camera, opaque, alpha,
						mode.equals("priority"));
				}
			}
			return out;
		};
	}

	/**
	 * Upload a frame of opaque actors as the GPU plugin does, through its upload threads if the ref has
	 * them. The actors share a few models that are animated again before every upload, as the client
	 * reuses its model arrays, so an upload that reads a model too late writes the wrong vertices.
	 *
	 * @param threads upload threads for refs that have them
	 * @param busy    other threads that keep a core busy all the time
	 */
	public static Workload actorUpload(int actors, int faces, int threads, int busy) throws Throwable
	{
		LabUploader.Actors uploader = new LabUploader().actors(threads);
		SimGpuModel[] models = new SimGpuModel[8];
		for (int i = 0; i < models.length; i++)
		{
			models[i] = SimGpuModel.create(faces, 0, 2 * i + 1); // odd ones have no transparent faces
		}
		int[][] at = new int[actors][];
		Random rnd = new Random(12);
		int total = 0;
		for (int i = 0; i < actors; i++)
		{
			total += models[i % models.length].getFaceCount();
			at[i] = new int[]{rnd.nextInt(2048), 4000 + rnd.nextInt(4800), 4000 + rnd.nextInt(4800)};
		}
		int bytes = total * 3 * 32; // as in modelUpload
		IntBuffer out = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder()).asIntBuffer();
		IntBuffer[] result = {out};
		int[] camera = {6400, -800, 6400};
		for (int i = 0; i < busy; i++)
		{
			Thread t = new Thread(() ->
			{
				while (true)
				{
					Thread.onSpinWait();
				}
			}, "busy");
			t.setDaemon(true);
			t.start();
		}
		return step ->
		{
			out.clear();
			for (int i = 0; i < actors; i++)
			{
				SimGpuModel model = models[i % models.length];
				model.animate(step + i + i / models.length); // a new pose each time a model is reused
				uploader.add(model, at[i][0] + step * 16 & 2047, at[i][1], 0, at[i][2], camera, out);
			}
			uploader.finish();
			return result;
		};
	}

	/**
	 * Turns world positions into view space x, y and depth.
	 */
	private static final class View implements Projection
	{
		private final int[] camera;
		private final float pitchSin;
		private final float pitchCos;
		private final float yawSin;
		private final float yawCos;

		private View(int[] camera, double pitch, double yaw)
		{
			this.camera = camera;
			pitchSin = (float) Math.sin(pitch);
			pitchCos = (float) Math.cos(pitch);
			yawSin = (float) Math.sin(yaw);
			yawCos = (float) Math.cos(yaw);
		}

		@Override
		public float[] project(float x, float y, float z)
		{
			return project(x, y, z, new float[3]);
		}

		@Override
		public float[] project(float x, float y, float z, float[] out)
		{
			x -= camera[0];
			y -= camera[1];
			z -= camera[2];
			float side = x * yawCos + z * yawSin;
			float ahead = z * yawCos - x * yawSin;
			out[0] = side;
			out[1] = y * pitchCos - ahead * pitchSin;
			out[2] = y * pitchSin + ahead * pitchCos;
			return out;
		}
	}

	/**
	 * Values as text. Some setting types have no toString, so their fields are listed instead.
	 */
	private static String describe(Object value) throws ReflectiveOperationException
	{
		StringBuilder out = new StringBuilder();
		if (value instanceof Object[] || value instanceof Collection)
		{
			for (Object o : value instanceof Collection ? ((Collection<?>) value).toArray() : (Object[]) value)
			{
				out.append(describe(o)).append(", ");
			}
			return "[" + out + "]";
		}
		if (value == null || value.getClass().getMethod("toString").getDeclaringClass() != Object.class)
		{
			return String.valueOf(value);
		}
		for (Field field : value.getClass().getDeclaredFields())
		{
			if (!Modifier.isStatic(field.getModifiers()))
			{
				field.setAccessible(true);
				out.append(field.getName()).append('=').append(describe(field.get(value))).append(", ");
			}
		}
		return value.getClass().getName() + "{" + out + "}";
	}

	private static class IdleOverlay extends Overlay
	{
		private IdleOverlay()
		{
			setPosition(OverlayPosition.DYNAMIC);
			setLayer(OverlayLayer.ABOVE_SCENE);
		}

		@Override
		public Dimension render(Graphics2D graphics)
		{
			return null;
		}
	}

	private static class BrokenOverlay extends IdleOverlay
	{
		@Override
		public Dimension render(Graphics2D graphics)
		{
			throw new IllegalStateException("simulated overlay bug");
		}
	}

	/**
	 * Draws with the state it is given, then leaves all of it changed.
	 */
	private static class MessyOverlay extends IdleOverlay
	{
		private final int id;

		private MessyOverlay(int id)
		{
			this.id = id;
		}

		@Override
		public Dimension render(Graphics2D graphics)
		{
			graphics.drawOval(100 + id * 60, 700, 50, 40);
			graphics.fillRect(110 + id * 60, 750, 30, 10);
			graphics.setStroke(new BasicStroke(3 + id));
			graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
			graphics.setPaint(new Color(200, id * 30, 0));
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			graphics.clipRect(0, 0, 500, 720);
			graphics.translate(7, 5);
			return null;
		}
	}

	private static class ShapeOverlay extends Overlay
	{
		private final Rectangle shape;

		private ShapeOverlay(int i)
		{
			shape = new Rectangle(300 + i * 37 % 900, 300 + i * 53 % 500, 40, 30);
			setPosition(OverlayPosition.DYNAMIC);
			setLayer(OverlayLayer.ABOVE_SCENE);
		}

		@Override
		public Dimension render(Graphics2D graphics)
		{
			graphics.setColor(Color.CYAN);
			graphics.draw(shape);
			return null;
		}
	}

	private static class TextOverlay extends OverlayPanel
	{
		private static final OverlayPosition[] CORNERS = {
			OverlayPosition.TOP_LEFT, OverlayPosition.TOP_RIGHT, OverlayPosition.BOTTOM_LEFT, OverlayPosition.BOTTOM_RIGHT
		};

		private static int step;

		private final int id;

		private TextOverlay(int id)
		{
			this.id = id;
			setPosition(CORNERS[id / 4 % CORNERS.length]);
			setLayer(OverlayLayer.UNDER_WIDGETS);
			getBounds().setLocation(new Point());
		}

		@Override
		public Dimension render(Graphics2D graphics)
		{
			if ((step + id) % 16 == 1)
			{
				return null; // overlays come and go
			}
			panelComponent.getChildren().add(LineComponent.builder().left("Overlay " + step).right(Integer.toString(id)).build());
			panelComponent.getChildren().add(LineComponent.builder().left("Status").right("Ready").rightColor(Color.GREEN).build());
			return super.render(graphics);
		}
	}
}
