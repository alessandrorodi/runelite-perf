/*
 * Copyright (c) 2026, alessandrorodi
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
package net.runelite.client.plugins.gpu;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.locks.LockSupport;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL33C.*;

/**
 * The longest frame while a new scene loads. Follows GpuPlugin.loadScene and swapScene: a loader thread
 * asks the client thread for mapped buffers, fills them while the old scene is still drawn, and then the
 * client thread swaps the scenes. Every strategy swaps in one step, so a frame shows one whole scene.
 */
class RegionChange
{
	private static final int SIZE = 23, OFFSET = 5; // zones per side, and around the 104x104 scene
	private static final int TEMPLATES = 64;
	private static final int ALPHA_FACES = 60;
	private static final int FRAME_NANOS = 1_000_000_000 / 144;
	private static final int FILL_NANOS_PER_FACE = 41; // measured for SceneUploader in docs/TOP-50.md
	private static final int FRAMES_AFTER_SWAP = 40;
	private static final int IDLE_FRAMES = 60;
	private static final int IN_FLIGHT = 2;
	private static final int BORDER_SHIFT = 5; // zones, a guess

	/** How buffers are made and how much of that one frame may do. A budget of 0 means all of it. */
	enum Strategy
	{
		UPSTREAM("upstream", false, 0),
		SPREAD_HALF("spread-0.5ms", false, 500_000),
		SPREAD_TWO("spread-2ms", false, 2_000_000),
		POOL("pool", true, 0),
		POOL_SPREAD("pool+spread-0.5ms", true, 500_000);

		final String label;
		final boolean pool;
		final long budget;

		Strategy(String label, boolean pool, long budget)
		{
			this.label = label;
			this.pool = pool;
			this.budget = budget;
		}
	}

	private static class Scenario
	{
		final String name;
		final int faces, shift;

		Scenario(String name, int faces, int shift)
		{
			this.name = name;
			this.faces = faces;
			this.shift = shift;
		}
	}

	/** One buffer for all new zones of a load. Deleted with the last zone that uses it. */
	private static class Pool
	{
		int buffer;
		int users;
		IntBuffer mapped;
	}

	private static class Slot
	{
		final int x, z;
		final Zone zone;
		final SyntheticScene.ZoneData data;
		int offset; // in ints, in the pool

		Slot(int x, int z, Zone zone, SyntheticScene.ZoneData data)
		{
			this.x = x;
			this.z = z;
			this.zone = zone;
			this.data = data;
		}
	}

	private final SyntheticScene.ZoneData[] templates;
	private final int faces;
	private final Map<Zone, Pool> pools = new IdentityHashMap<>();
	private Zone[][] zones = new Zone[SIZE][SIZE];
	private int worldX;

	private RegionChange(int faces)
	{
		this.faces = faces;
		templates = SyntheticScene.generate(TEMPLATES, faces, ALPHA_FACES);
	}

	private SyntheticScene.ZoneData dataAt(int wx, int z)
	{
		return templates[((wx * 73 + z) * 0x9E3779B9 >>> 16) % TEMPLATES];
	}

	/** As GpuPlugin.canReuse: a zone is kept if all its neighbours were loaded too. */
	private boolean canReuse(int oldX, int z)
	{
		return zones[0][0] != null && oldX > 0 && oldX < SIZE - 1 && z > 0 && z < SIZE - 1;
	}

	private int newZones(int targetX)
	{
		int n = 0;
		for (int x = 0; x < SIZE; ++x)
		{
			for (int z = 0; z < SIZE; ++z)
			{
				n += canReuse(x + targetX - worldX, z) ? 0 : 1;
			}
		}
		return n;
	}

	/** One scene load. {@link #frame} runs on the client thread at the start of every frame. */
	private class Load
	{
		final Strategy strategy;
		final int targetX;
		final Zone[][] next = new Zone[SIZE][SIZE];
		final List<Slot> fresh = new ArrayList<>();
		final Deque<Zone> retired = new ArrayDeque<>();
		private final Thread loader = new Thread(this::fill, "loader");
		private Pool pool;
		private int created, finished; // only used on the client thread
		private int ready, filled; // guarded by this
		private Throwable failure;
		boolean swapped;

		Load(Strategy strategy, int targetX)
		{
			this.strategy = strategy;
			this.targetX = targetX;
			int dx = targetX - worldX;
			for (int x = 0; x < SIZE; ++x)
			{
				for (int z = 0; z < SIZE; ++z)
				{
					if (canReuse(x + dx, z))
					{
						next[x][z] = zones[x + dx][z];
						continue;
					}
					next[x][z] = new Zone();
					fresh.add(new Slot(x, z, next[x][z], dataAt(targetX + x, z)));
				}
			}
			Map<Zone, Boolean> kept = new IdentityHashMap<>();
			for (Zone[] row : next)
			{
				for (Zone zone : row)
				{
					kept.put(zone, true);
				}
			}
			for (Zone[] row : zones)
			{
				for (Zone zone : row)
				{
					if (zone != null && !kept.containsKey(zone))
					{
						retired.add(zone);
					}
				}
			}
			loader.setDaemon(true);
			loader.start();
		}

		boolean done()
		{
			return swapped && retired.isEmpty();
		}

		/** Returns whether the new scene was swapped in, and so has to be drawn from this frame on. */
		boolean frame()
		{
			long budget = strategy.budget;
			long end = System.nanoTime() + budget;
			if (created < fresh.size())
			{
				create(budget, end);
			}
			if (swapped)
			{
				retire(budget, end);
				return false;
			}
			int available;
			synchronized (this)
			{
				if (failure != null)
				{
					throw new IllegalStateException(failure);
				}
				available = filled;
			}
			if (budget == 0 || strategy.pool)
			{
				if (available < fresh.size() || created < fresh.size())
				{
					return false;
				}
				if (budget == 0)
				{
					retire(0, 0); // upstream frees the old zones first
				}
				finishAll();
			}
			else
			{
				while (finished < available && System.nanoTime() < end)
				{
					fresh.get(finished++).zone.unmap();
				}
				if (finished < fresh.size())
				{
					return false;
				}
			}
			for (Slot s : fresh)
			{
				s.zone.initialized = true;
			}
			zones = next;
			worldX = targetX;
			swapped = true;
			return true;
		}

		private void create(long budget, long end)
		{
			if (strategy.pool && pool == null)
			{
				createPool();
			}
			do
			{
				Slot s = fresh.get(created++);
				s.data.copyLayout(s.zone);
				if (strategy.pool)
				{
					s.zone.glVao = vao(pool.buffer, s.offset);
					s.zone.glVaoA = vao(pool.buffer, s.offset + s.data.opaque.length);
					s.zone.bufLen = s.data.opaque.length / (Zone.VERT_SIZE / 4);
					s.zone.bufLenA = s.data.alpha.length / (Zone.VERT_SIZE / 4);
				}
				else
				{
					s.zone.init(buffer(s.data.opaque.length), buffer(s.data.alpha.length));
				}
			}
			while (created < fresh.size() && (budget == 0 || System.nanoTime() < end));
			if (!strategy.pool)
			{
				setReady(created);
			}
		}

		private void createPool()
		{
			pool = new Pool();
			int ints = 0;
			for (Slot s : fresh)
			{
				s.offset = ints;
				ints += s.data.opaque.length + s.data.alpha.length;
				pools.put(s.zone, pool);
			}
			pool.users = fresh.size();
			pool.buffer = glGenBuffers();
			glBindBuffer(GL_ARRAY_BUFFER, pool.buffer);
			glBufferData(GL_ARRAY_BUFFER, ints * 4L, GL_STATIC_DRAW);
			ByteBuffer mapped = glMapBufferRange(GL_ARRAY_BUFFER, 0, ints * 4L, GL_MAP_WRITE_BIT);
			glBindBuffer(GL_ARRAY_BUFFER, 0);
			if (mapped == null)
			{
				throw new IllegalStateException("could not map the pool");
			}
			pool.mapped = mapped.asIntBuffer();
			setReady(fresh.size());
		}

		private void finishAll()
		{
			if (strategy.pool)
			{
				glBindBuffer(GL_ARRAY_BUFFER, pool.buffer);
				glUnmapBuffer(GL_ARRAY_BUFFER);
				glBindBuffer(GL_ARRAY_BUFFER, 0);
				pool.mapped = null;
				return;
			}
			for (Slot s : fresh)
			{
				s.zone.unmap();
			}
		}

		private void retire(long budget, long end)
		{
			while (!retired.isEmpty())
			{
				free(retired.poll());
				if (budget != 0 && System.nanoTime() >= end)
				{
					return;
				}
			}
		}

		private synchronized void setReady(int n)
		{
			ready = n;
			notifyAll();
		}

		/** The loader thread. Takes as long as SceneUploader would for the same number of faces. */
		private void fill()
		{
			try
			{
				for (int i = 0; i < fresh.size(); ++i)
				{
					synchronized (this)
					{
						while (ready <= i)
						{
							wait();
						}
					}
					long end = System.nanoTime() + (long) FILL_NANOS_PER_FACE * (faces + ALPHA_FACES);
					Slot s = fresh.get(i);
					if (strategy.pool)
					{
						IntBuffer to = pool.mapped.duplicate();
						to.position(s.offset);
						to.put(s.data.opaque).put(s.data.alpha);
					}
					else
					{
						s.zone.vboO.vb.put(s.data.opaque);
						s.zone.vboA.vb.put(s.data.alpha);
					}
					while (System.nanoTime() < end)
					{
						Thread.onSpinWait();
					}
					synchronized (this)
					{
						filled = i + 1;
					}
				}
			}
			catch (Throwable t)
			{
				synchronized (this)
				{
					failure = t;
				}
			}
		}
	}

	private static VBO buffer(int ints)
	{
		VBO vbo = new VBO(ints * 4);
		vbo.init(GL_STATIC_DRAW);
		vbo.map();
		return vbo;
	}

	/** Zone.setupVao with an offset into the buffer. */
	private static int vao(int buffer, int offsetInts)
	{
		int vao = glGenVertexArrays();
		long base = offsetInts * 4L;
		glBindVertexArray(vao);
		glBindBuffer(GL_ARRAY_BUFFER, buffer);
		glEnableVertexAttribArray(0);
		glVertexAttribPointer(0, 4, GL_SHORT, false, Zone.VERT_SIZE, base);
		glEnableVertexAttribArray(1);
		glVertexAttribIPointer(1, 1, GL_INT, Zone.VERT_SIZE, base + 8);
		glEnableVertexAttribArray(2);
		glVertexAttribIPointer(2, 4, GL_SHORT, Zone.VERT_SIZE, base + 12);
		glBindVertexArray(0);
		glBindBuffer(GL_ARRAY_BUFFER, 0);
		return vao;
	}

	private void free(Zone zone)
	{
		zone.free();
		Pool pool = pools.remove(zone);
		if (pool != null && --pool.users == 0)
		{
			glDeleteBuffers(pool.buffer);
		}
	}

	private void freeAll()
	{
		for (Zone[] row : zones)
		{
			for (Zone zone : row)
			{
				if (zone != null)
				{
					free(zone);
				}
			}
		}
		zones = new Zone[SIZE][SIZE];
	}

	private void draw(View view)
	{
		for (int[] v : view.visible)
		{
			zones[v[0]][v[1]].renderOpaque(v[0] - OFFSET, v[1] - OFFSET, 0, 0, 3, SyntheticScene.none());
		}
		// alpha buffers are drawn unsorted, which is enough to use every new buffer
		for (int[] v : view.visible)
		{
			Zone zone = zones[v[0]][v[1]];
			glUniform3i(GpuPlugin.uniBase, v[0] - OFFSET << 10, 0, v[1] - OFFSET << 10);
			glBindVertexArray(zone.glVaoA);
			glDrawArrays(GL_TRIANGLES, 0, zone.bufLenA);
		}
	}

	/** Loads a scene as fast as possible, without timing it. */
	private void loadNow(Strategy strategy, int targetX)
	{
		Load load = new Load(strategy, targetX);
		while (!load.done())
		{
			load.frame();
			Thread.onSpinWait();
		}
	}

	private static class Timing
	{
		double steady, longest, beforeSwap, swap, afterSwap, gpuLongest, loadMillis;
		int late; // frames longer than a 144 Hz frame
	}

	private static class Target
	{
		final GpuBench.Workload size;
		final SceneProgram program = new SceneProgram(false, false, false);
		final int fbo, resolved, ubo = glGenBuffers();
		final View[] path;

		Target(int width, int height, int samples, int views)
		{
			size = new GpuBench.Workload("region", width, height, samples, 90, 0);
			fbo = GpuBench.framebuffer(width, height, samples);
			resolved = GpuBench.framebuffer(width, height, 0);
			path = new View[views];
			for (int i = 0; i < views; ++i)
			{
				path[i] = new View(i, views, width, height, SIZE, OFFSET, 90);
			}
		}

		void render(RegionChange scene, int frame)
		{
			View view = path[frame % path.length];
			GpuBench.prepare(program, view, fbo, ubo, size);
			scene.draw(view);
			GpuBench.resolve(fbo, resolved, size);
		}

		void free()
		{
			glDeleteProgram(program.id);
			glDeleteBuffers(ubo);
			GpuBench.deleteFramebuffer(fbo);
			GpuBench.deleteFramebuffer(resolved);
		}
	}

	/**
	 * Draws at 144 frames per second while a load runs, and measures the work of every frame. Without a
	 * strategy nothing is loaded, which gives the longest frame that the machine's own noise causes.
	 */
	private Timing timedLoad(Strategy strategy, int targetX, Target target)
	{
		int[] queries = new int[IN_FLIGHT];
		long[] fences = new long[IN_FLIGHT];
		glGenQueries(queries);
		List<Double> millis = new ArrayList<>();
		Timing out = new Timing();
		Load load = null;
		int before = 20, swapFrame = -1, started = before;
		long loadStart = 0, tick = System.nanoTime();
		for (int f = 0; strategy == null ? f < before + IDLE_FRAMES
			: load == null || !load.done() || f < swapFrame + FRAMES_AFTER_SWAP; ++f)
		{
			if (f == before && strategy != null)
			{
				load = new Load(strategy, targetX);
				loadStart = System.nanoTime();
			}
			int slot = f % IN_FLIGHT;
			long start = System.nanoTime();
			glBeginQuery(GL_TIME_ELAPSED, queries[slot]);
			boolean swap = load != null && load.frame();
			target.render(this, f);
			glEndQuery(GL_TIME_ELAPSED);
			fences[slot] = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
			glFlush();
			int oldest = (f + 1) % IN_FLIGHT;
			if (fences[oldest] != 0)
			{
				double gpu = collect(queries, fences, oldest);
				if (f - 1 >= started)
				{
					out.gpuLongest = Math.max(out.gpuLongest, gpu);
				}
			}
			long now = System.nanoTime();
			millis.add((now - start) / 1e6);
			if (swap)
			{
				swapFrame = f;
				out.loadMillis = (now - loadStart) / 1e6;
			}
			tick = Math.max(tick + FRAME_NANOS, now);
			while (tick - System.nanoTime() > 2_500_000)
			{
				LockSupport.parkNanos(500_000);
			}
			while (System.nanoTime() < tick)
			{
				Thread.onSpinWait();
			}
		}
		for (int i = 0; i < IN_FLIGHT; ++i)
		{
			if (fences[i] != 0)
			{
				out.gpuLongest = Math.max(out.gpuLongest, collect(queries, fences, i));
			}
		}
		glDeleteQueries(queries);

		double[] steady = new double[before - 5];
		for (int f = 0; f < millis.size(); ++f)
		{
			double ms = millis.get(f);
			if (f < before)
			{
				if (f >= 5)
				{
					steady[f - 5] = ms;
				}
				continue;
			}
			out.longest = Math.max(out.longest, ms);
			out.late += ms > FRAME_NANOS / 1e6 ? 1 : 0;
			if (f < swapFrame)
			{
				out.beforeSwap = Math.max(out.beforeSwap, ms);
			}
			else if (f == swapFrame)
			{
				out.swap = ms;
			}
			else
			{
				out.afterSwap = Math.max(out.afterSwap, ms);
			}
		}
		out.steady = GpuBench.Results.median(steady);
		return out;
	}

	private static double collect(int[] queries, long[] fences, int slot)
	{
		while (glClientWaitSync(fences[slot], GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L) == GL_TIMEOUT_EXPIRED)
		{
			continue;
		}
		glDeleteSync(fences[slot]);
		fences[slot] = 0;
		return glGetQueryObjecti64(queries[slot], GL_QUERY_RESULT) / 1e6;
	}

	/**
	 * Every frame of a load has to be the whole old scene up to the swap, and the whole new scene from it
	 * on. Afterwards every zone's buffers have to hold that zone's data, including zones out of view.
	 */
	private static boolean correct(Scenario scenario, Strategy strategy, Target target)
	{
		RegionChange scene = new RegionChange(scenario.faces);
		int views = target.path.length;
		int[][] wanted = new int[views * 2][];
		// the new scene first, built on its own by upstream's strategy
		for (int which = 1; which >= 0; --which)
		{
			scene.freeAll();
			scene.loadNow(which == 1 ? Strategy.UPSTREAM : strategy, which * scenario.shift);
			for (int v = 0; v < views; ++v)
			{
				target.render(scene, v);
				wanted[which * views + v] = GpuBench.readPixels(target.resolved, target.size);
			}
		}
		if (Arrays.equals(wanted[0], wanted[views]))
		{
			throw new IllegalStateException("both scenes look the same");
		}

		Load load = scene.new Load(strategy, scenario.shift);
		int wrong = 0, frames = 0, after = 0;
		while (!load.done() || after < views * 2)
		{
			load.frame();
			after += load.swapped ? 1 : 0;
			target.render(scene, frames);
			int[] image = GpuBench.readPixels(target.resolved, target.size);
			wrong += Arrays.equals(image, wanted[(load.swapped ? views : 0) + frames % views]) ? 0 : 1;
			++frames;
		}
		int badZones = 0;
		for (int x = 0; x < SIZE; ++x)
		{
			for (int z = 0; z < SIZE; ++z)
			{
				SyntheticScene.ZoneData data = scene.dataAt(scene.worldX + x, z);
				Zone zone = scene.zones[x][z];
				badZones += holds(zone.glVao, data.opaque) && holds(zone.glVaoA, data.alpha) ? 0 : 1;
			}
		}
		scene.freeAll();
		GpuBench.checkGl();
		boolean ok = wrong == 0 && badZones == 0;
		System.out.printf("  check %-18s %-18s %s%n", scenario.name, strategy.label, ok
			? "ok, " + frames + " frames and " + SIZE * SIZE + " zones"
			: "WRONG: " + wrong + " of " + frames + " frames, " + badZones + " zones");
		return ok;
	}

	/** Reads back what a vertex array points at. */
	private static boolean holds(int vao, int[] data)
	{
		glBindVertexArray(vao);
		int buffer = glGetVertexAttribi(0, GL_VERTEX_ATTRIB_ARRAY_BUFFER_BINDING);
		long offset = glGetVertexAttribPointer(0, GL_VERTEX_ATTRIB_ARRAY_POINTER);
		glBindVertexArray(0);
		int[] got = new int[data.length];
		IntBuffer buf = BufferUtils.createIntBuffer(data.length);
		glBindBuffer(GL_ARRAY_BUFFER, buffer);
		glGetBufferSubData(GL_ARRAY_BUFFER, offset, buf);
		glBindBuffer(GL_ARRAY_BUFFER, 0);
		buf.get(got);
		return Arrays.equals(got, data);
	}

	static boolean run(StringBuilder json, int rounds, boolean full, boolean software, long deadline)
	{
		System.out.println("\nregion change: the longest frame while a new scene loads, drawn at 144 frames per second");
		boolean ok = true;
		Target checkTarget = new Target(480, 270, 0, 4);
		for (Scenario s : new Scenario[]{new Scenario("teleport", 300, 1000), new Scenario("region border", 300, BORDER_SHIFT)})
		{
			for (Strategy strategy : Strategy.values())
			{
				ok &= correct(s, strategy, checkTarget);
			}
		}
		checkTarget.free();

		Scenario[] scenarios = !full ? new Scenario[]{new Scenario("teleport", 300, 1000), new Scenario("region border", 300, BORDER_SHIFT)}
			: new Scenario[]{
				new Scenario("teleport", 2500, 1000),
				new Scenario("region border", 2500, BORDER_SHIFT),
				new Scenario("teleport, dense", 8000, 1000)};
		Target target = software ? new Target(480, 270, 0, 60) : new Target(3840, 2160, 2, 240);
		json.append("    {\"name\": \"region-change\", \"outputs_identical\": ").append(ok)
			.append(", \"frame_rate\": 144, \"width\": ").append(target.size.width)
			.append(", \"height\": ").append(target.size.height).append(", \"scenarios\": [\n");
		long share = (deadline - System.nanoTime()) / (scenarios.length + 1);
		for (int i = 0; i < scenarios.length; ++i)
		{
			measure(json, scenarios[i], rounds, target, System.nanoTime() + share);
			json.append(i == scenarios.length - 1 ? "\n" : ",\n");
		}
		json.append("    ]}");
		target.free();
		GpuBench.checkGl();
		return ok;
	}

	private static void measure(StringBuilder json, Scenario scenario, int rounds, Target target, long until)
	{
		RegionChange scene = new RegionChange(scenario.faces);
		Strategy[] strategies = Strategy.values();
		List<List<Timing>> timings = new ArrayList<>();
		for (Strategy ignored : strategies)
		{
			timings.add(new ArrayList<>());
		}
		int fresh = 0;
		List<Timing> idle = new ArrayList<>();
		Random random = new Random(11);
		for (int round = -1; round < rounds && (round < 3 || System.nanoTime() < until); ++round)
		{
			scene.freeAll();
			scene.loadNow(Strategy.UPSTREAM, 0);
			Timing quiet = scene.timedLoad(null, 0, target);
			if (round >= 0)
			{
				idle.add(quiet);
			}
			for (int v : GpuBench.shuffled(strategies.length, random))
			{
				// the scene that is replaced was made by the same strategy
				scene.freeAll();
				scene.loadNow(strategies[v], 0);
				glFinish();
				fresh = scene.newZones(scenario.shift);
				Timing t = scene.timedLoad(strategies[v], scenario.shift, target);
				if (round >= 0) // the first round warms up
				{
					timings.get(v).add(t);
				}
			}
		}
		GpuBench.checkGl();
		scene.freeAll();
		report(json, scenario, fresh, timings, GpuBench.Results.median(idle.stream().mapToDouble(t -> t.longest).toArray()));
	}

	private static void report(StringBuilder json, Scenario scenario, int fresh, List<List<Timing>> timings, double idle)
	{
		int rounds = timings.get(0).size();
		System.out.printf("%n%s: %d faces per zone, %d new zones, %d rounds. Median ms. Longest frame without a load: %.2f%n",
			scenario.name, scenario.faces, fresh, rounds, idle);
		System.out.printf("  %-18s %-34s %-8s %-9s %-8s %-8s %-8s %-6s %s%n", "", "longest frame", "worst",
			"creating", "swap", "after", "GPU", "late", "load time");
		json.append(String.format(Locale.ROOT, "      {\"name\": \"%s\", \"faces_per_zone\": %d, \"new_zones\": %d, \"rounds\": %d, \"longest_frame_without_load_ms\": %.4f, \"variants\": [%n",
			scenario.name, scenario.faces, fresh, rounds, idle));
		Strategy[] strategies = Strategy.values();
		for (int v = 0; v < strategies.length; ++v)
		{
			List<Timing> list = timings.get(v);
			double[] ratio = new double[rounds];
			for (int r = 0; r < rounds; ++r)
			{
				ratio[r] = Math.log(timings.get(0).get(r).longest / list.get(r).longest);
			}
			double[] ci = GpuBench.Results.interval(ratio);
			double[] longest = list.stream().mapToDouble(t -> t.longest).toArray();
			double median = GpuBench.Results.median(longest);
			double worst = Arrays.stream(longest).max().orElse(0);
			double create = GpuBench.Results.median(list.stream().mapToDouble(t -> t.beforeSwap).toArray());
			double swap = GpuBench.Results.median(list.stream().mapToDouble(t -> t.swap).toArray());
			double after = GpuBench.Results.median(list.stream().mapToDouble(t -> t.afterSwap).toArray());
			double gpu = GpuBench.Results.median(list.stream().mapToDouble(t -> t.gpuLongest).toArray());
			double late = GpuBench.Results.median(list.stream().mapToDouble(t -> t.late).toArray());
			double load = GpuBench.Results.median(list.stream().mapToDouble(t -> t.loadMillis).toArray());
			double steady = GpuBench.Results.median(list.stream().mapToDouble(t -> t.steady).toArray());
			System.out.printf("  %-18s %-34s %-8.2f %-9.2f %-8.2f %-8.2f %-8.2f %-6.1f %.0f%n", strategies[v].label,
				v == 0 ? String.format("%.2f (steady %.2f)", median, steady)
					: String.format("%.2f  %.2fx (%.2f to %.2f)", median, ci[0], ci[1], ci[2]),
				worst, create, swap, after, gpu, late, load);
			json.append(String.format(Locale.ROOT, "        {\"name\": \"%s\", \"longest_frame_ms\": %.4f, \"speedup\": %.4f, \"low\": %.4f, \"high\": %.4f, "
					+ "\"worst_ms\": %.4f, \"longest_before_swap_ms\": %.4f, \"swap_frame_ms\": %.4f, \"longest_after_swap_ms\": %.4f, "
					+ "\"longest_gpu_ms\": %.4f, \"frames_over_6.9_ms\": %.1f, \"load_ms\": %.2f, \"steady_frame_ms\": %.4f, \"longest_by_round\": %s}%s%n",
				strategies[v].label, median, ci[0], ci[1], ci[2], worst, create, swap, after, gpu, late, load, steady,
				Arrays.toString(Arrays.stream(longest).map(d -> Math.round(d * 1e4) / 1e4).toArray()), v == strategies.length - 1 ? "" : ","));
		}
		json.append("      ]}");
	}
}
