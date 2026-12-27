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

import java.lang.invoke.MethodHandle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.api.Renderable;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcSpawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.task.Schedule;
import net.runelite.client.task.Scheduler;
import perflab.sim.Reflect;
import perflab.sim.SimClient;
import perflab.sim.SimModel;
import perflab.sim.Stubs;

public final class EventWorkloads
{
	private static final MethodHandle DRAIN = Reflect.method(ClientThread.class, "invoke");

	private EventWorkloads()
	{
	}

	/**
	 * Shared by all handlers of a workload. The updates do not commute, so the final value also
	 * proves the order handlers ran in, at the cost of a single field read per operation.
	 */
	public static class Counter
	{
		private long value;

		void mix(int salt)
		{
			value = value * 31 + salt;
		}
	}

	/**
	 * Plugins come in several classes, so dispatch call sites see several receivers.
	 */
	public abstract static class Plugin
	{
		protected final Counter counter;

		protected Plugin(Counter counter)
		{
			this.counter = counter;
		}
	}

	public static class PluginA extends Plugin
	{
		public PluginA(Counter counter)
		{
			super(counter);
		}

		@Subscribe
		public void onClientTick(ClientTick e)
		{
			counter.mix(1);
		}

		@Subscribe
		public void onGameTick(GameTick e)
		{
			counter.mix(2);
		}

		@Subscribe
		public void onBeforeRender(BeforeRender e)
		{
			counter.mix(3);
		}
	}

	public static class PluginB extends Plugin
	{
		public PluginB(Counter counter)
		{
			super(counter);
		}

		@Subscribe(priority = 1)
		public void onClientTick(ClientTick e)
		{
			counter.mix(4);
		}

		@Subscribe
		public void onGameTick(GameTick e)
		{
			counter.mix(5);
		}

		@Subscribe
		public void onBeforeRender(BeforeRender e)
		{
			counter.mix(6);
		}
	}

	public static class PluginC extends Plugin
	{
		public PluginC(Counter counter)
		{
			super(counter);
		}

		@Subscribe(priority = -1)
		public void onClientTick(ClientTick e)
		{
			counter.mix(7);
		}

		@Subscribe
		public void onGameTick(GameTick e)
		{
			counter.mix(8);
		}

		@Subscribe
		public void onBeforeRender(BeforeRender e)
		{
			counter.mix(9);
		}
	}

	public static class ThrowingPlugin extends Plugin
	{
		public ThrowingPlugin(Counter counter)
		{
			super(counter);
		}

		@Subscribe
		public void onClientTick(ClientTick e)
		{
			throw new IllegalStateException("simulated plugin bug");
		}
	}

	private static Plugin plugin(int i, Counter counter)
	{
		return i % 3 == 0 ? new PluginA(counter) : i % 3 == 1 ? new PluginB(counter) : new PluginC(counter);
	}

	private static EventBus strictBus()
	{
		return new EventBus(t ->
		{
			throw new IllegalStateException(t);
		});
	}

	/**
	 * Post one event to {@code plugins} healthy handlers and {@code throwing} broken ones.
	 */
	public static Workload post(int plugins, int throwing)
	{
		Counter counter = new Counter();
		EventBus bus = new EventBus(t -> counter.mix(-1));
		for (int i = 0; i < plugins + throwing; i++)
		{
			bus.register(i < plugins ? plugin(i, counter) : new ThrowingPlugin(counter));
		}
		ClientTick event = new ClientTick();
		return step ->
		{
			bus.post(event);
			return counter.value;
		};
	}

	/**
	 * Toggle one plugin off and on while {@code plugins} others stay registered.
	 */
	public static Workload toggle(int plugins)
	{
		Counter counter = new Counter();
		EventBus bus = strictBus();
		for (int i = 0; i < plugins; i++)
		{
			bus.register(plugin(i, counter));
		}
		Plugin toggled = plugin(1, counter);
		bus.register(toggled);
		ClientTick event = new ClientTick();
		return step ->
		{
			bus.unregister(toggled);
			bus.register(toggled);
			bus.post(event);
			return counter.value;
		};
	}

	/**
	 * Register {@code plugins} plugins on an empty bus, as startup does.
	 */
	public static Workload registerAll(int plugins)
	{
		Counter counter = new Counter();
		List<Plugin> all = new ArrayList<>();
		for (int i = 0; i < plugins; i++)
		{
			all.add(plugin(i, counter));
		}
		ClientTick event = new ClientTick();
		return step ->
		{
			EventBus bus = strictBus();
			for (Plugin p : all)
			{
				bus.register(p);
			}
			bus.post(event);
			return counter.value;
		};
	}

	public static class Scheduled
	{
		protected final Counter counter;

		public Scheduled(Counter counter)
		{
			this.counter = counter;
		}

		@Schedule(period = 1, unit = ChronoUnit.DAYS)
		public void rarely()
		{
			counter.mix(1);
		}
	}

	public static class Due extends Scheduled
	{
		private final int id;

		public Due(Counter counter, int id)
		{
			super(counter);
			this.id = id;
		}

		// A negative period has always elapsed, whatever the clock's resolution.
		@Schedule(period = -1, unit = ChronoUnit.DAYS)
		public void always()
		{
			super.counter.mix(id);
		}
	}

	/**
	 * A scheduler tick on which {@code due} methods run. On almost every real tick none do.
	 */
	public static Workload schedulerTick(int methods, int due)
	{
		Counter counter = new Counter();
		Scheduler scheduler = Reflect.construct(Scheduler.class, (ScheduledExecutorService) null);
		for (int i = 0; i < methods; i++)
		{
			scheduler.register(new Scheduled(counter));
		}
		for (int i = 0; i < due; i++)
		{
			scheduler.register(new Due(counter, i));
		}
		Due removed = new Due(counter, -7);
		scheduler.register(removed);
		scheduler.unregister(removed);
		return step ->
		{
			scheduler.tick();
			return counter.value;
		};
	}

	/**
	 * Queue {@code tasks} tasks and drain them on the client thread. One in four asks to run again.
	 */
	public static Workload clientThread(int tasks)
	{
		Client client = SimClient.create(1, 1, false);
		ClientThread thread = new ClientThread();
		Reflect.set(thread, "client", client);
		Counter counter = new Counter();
		return step ->
		{
			for (int i = 0; i < tasks; i++)
			{
				int id = i;
				int[] left = {i % 4 == 0 ? 2 : 1};
				thread.invokeLater((BooleanSupplier) () ->
				{
					counter.mix(id);
					return --left[0] == 0;
				});
			}
			DRAIN.invokeExact(thread);
			DRAIN.invokeExact(thread);
			return counter.value;
		};
	}

	/**
	 * The client thread entry points the queue benchmark leaves out: immediate and end-of-tick
	 * tasks, and a task that throws.
	 */
	public static Workload clientThreadPaths()
	{
		ClientThread thread = new ClientThread();
		Reflect.set(thread, "client", SimClient.create(1, 1, false));
		MethodHandle tickEnd = Reflect.method(ClientThread.class, "invokeTickEnd");
		Counter counter = new Counter();
		return step ->
		{
			thread.invokeAtTickEnd(() -> counter.mix(1));
			thread.invokeLater(() -> counter.mix(2));
			thread.invoke(() -> counter.mix(3));
			thread.invokeLater((Runnable) () ->
			{
				throw new IllegalStateException("simulated task bug");
			});
			thread.invokeLater(() -> counter.mix(4));
			DRAIN.invokeExact(thread);
			tickEnd.invokeExact(thread);
			return counter.value;
		};
	}

	/**
	 * Ask {@code callbacks} render callbacks whether to draw each of {@code entities} entities.
	 */
	public static Workload renderCallbacks(int callbacks, int entities)
	{
		RenderCallbackManager manager = new RenderCallbackManager();
		for (int i = 0; i < callbacks; i++)
		{
			manager.register(callback(i));
		}
		Renderable[] renderables = new Renderable[entities];
		for (int i = 0; i < entities; i++)
		{
			renderables[i] = SimModel.create(8, i);
		}
		return step ->
		{
			long drawn = 0;
			for (Renderable r : renderables)
			{
				drawn = drawn * 31 + (manager.addEntity(r, false) ? 1 : 2);
			}
			return drawn;
		};
	}

	/**
	 * Callbacks for tiles and objects, and removal of a callback.
	 */
	public static Workload sceneCallbacks()
	{
		RenderCallbackManager manager = new RenderCallbackManager();
		Scene scene = Stubs.inert(Object.class, Scene.class);
		Tile[] tiles = {Stubs.inert(Object.class, Tile.class), Stubs.inert(Object.class, Tile.class)};
		TileObject[] objects = {Stubs.inert(Object.class, TileObject.class), Stubs.inert(Object.class, TileObject.class)};
		RenderCallback hideFirst = new RenderCallback()
		{
			@Override
			public boolean drawTile(Scene s, Tile tile)
			{
				return s != scene || tile != tiles[0];
			}

			@Override
			public boolean drawObject(Scene s, TileObject object)
			{
				return s != scene || object != objects[0];
			}
		};
		manager.register(callback(0));
		return step ->
		{
			StringBuilder out = new StringBuilder();
			for (int pass = 0; pass < 3; pass++)
			{
				if (pass == 1)
				{
					manager.register(hideFirst);
				}
				if (pass == 2)
				{
					manager.unregister(hideFirst);
				}
				for (int i = 0; i < 2; i++)
				{
					out.append(manager.drawTile(scene, tiles[i])).append(manager.drawObject(scene, objects[i]));
				}
			}
			return out.toString();
		};
	}

	private static RenderCallback callback(int kind)
	{
		// two classes, so the call site is not monomorphic
		return kind % 2 == 0 ? new HideMultiples(kind + 5) : new HideRemainder(kind + 6);
	}

	private static final class HideMultiples implements RenderCallback
	{
		private final int divisor;

		private HideMultiples(int divisor)
		{
			this.divisor = divisor;
		}

		@Override
		public boolean addEntity(Renderable renderable, boolean ui)
		{
			return ((SimModel) renderable).id() % divisor != 0;
		}
	}

	private static final class HideRemainder implements RenderCallback
	{
		private final int divisor;

		private HideRemainder(int divisor)
		{
			this.divisor = divisor;
		}

		@Override
		public boolean addEntity(Renderable renderable, boolean ui)
		{
			return ui || ((SimModel) renderable).id() % divisor != 1;
		}
	}

	public static class PluginChild extends PluginA
	{
		public PluginChild(Counter counter)
		{
			super(counter);
		}

		@Subscribe(priority = 5)
		public void onNpcSpawned(NpcSpawned e)
		{
			counter.mix(50);
		}
	}

	/**
	 * Everything the bus offers besides posting to annotated methods: function subscribers with
	 * priorities, inherited handlers, both kinds of removal, and events nobody handles.
	 */
	public static Workload lifecycle()
	{
		Counter counter = new Counter();
		EventBus bus = strictBus();
		bus.register(new PluginB(counter));
		PluginChild child = new PluginChild(counter);
		NpcSpawned spawned = new NpcSpawned(null);
		return step ->
		{
			EventBus.Subscriber low = bus.register(ClientTick.class, e -> counter.mix(11), -9);
			EventBus.Subscriber high = bus.register(ClientTick.class, e -> counter.mix(12), 9);
			bus.register(child);
			bus.post(new ClientTick());
			bus.post(spawned);
			bus.unregister(high);
			bus.post(new ClientTick());
			bus.unregister(child);
			bus.post(spawned);
			bus.post(new ClientTick());
			bus.unregister(low);
			bus.post(new ClientTick());
			bus.post(new GameTick());
			return counter.value;
		};
	}
}
