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

import java.io.IOException;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import org.lwjgl.BufferUtils;
import static org.lwjgl.glfw.GLFW.*;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL45C.*;

/**
 * Offscreen GPU benchmark of upstream's zone draw path and interface upload against candidates. Runs
 * no part of the client: only upstream's Zone, VBO and shaders on a generated scene, in a hidden window.
 */
public class GpuBench
{
	static final float BRIGHTNESS = 0.8f;
	private static final int PATH = 240; // camera positions
	private static final String[] METRICS = {"gpu_ms", "cpu_submit_ms", "frame_ms"};

	private static final String[] SCENE_VARIANTS = {
		"upstream", "fragment", "fragment+table", "indirect", "indirect+fragment+table", "indirect+fragment+table+nearest"};
	private static final String[] UPLOAD_VARIANTS = {"upstream", "persistent", "fallback"};
	private static final String[] SCREENSHOT_VARIANTS = {"upstream", "deferred"};

	private static Path outDir;
	private static long deadline;
	private static final StringBuilder json = new StringBuilder();
	private static boolean identical = true;

	static class Workload
	{
		final String name;
		final int width, height, samples, drawDistance, faces;

		Workload(String name, int width, int height, int samples, int drawDistance, int faces)
		{
			this.name = name;
			this.width = width;
			this.height = height;
			this.samples = samples;
			this.drawDistance = drawDistance;
			this.faces = faces;
		}
	}

	public static void main(String[] args) throws Exception
	{
		Locale.setDefault(Locale.ROOT); // JSON needs a decimal point on every system
		String mode = args.length > 0 ? args[0] : "smoke";
		boolean check = mode.equals("check"); // every full workload, but too few frames to measure
		boolean region = mode.equals("region"); // only the region change and the screenshots, at full length
		boolean full = mode.equals("full") || check || region;
		if (!full && !mode.equals("smoke"))
		{
			throw new IllegalArgumentException("mode must be smoke, region or full");
		}
		outDir = Paths.get(args.length > 1 ? args[1] : "results");
		Files.createDirectories(outDir);
		int minutes = region ? 10 : full ? 17 : 3;
		deadline = System.nanoTime() + (region ? 8 : minutes) * 60_000_000_000L;
		System.out.println(mode + " run: about " + (region ? "4 to " : full ? "6 to " : "1 to ") + minutes
			+ " minutes. No window opens. Results go to the results folder.");

		if (!glfwInit())
		{
			throw new IllegalStateException("could not start GLFW");
		}
		glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
		glfwWindowHint(GLFW_FOCUSED, GLFW_FALSE);
		glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4);
		glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 5);
		glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
		long window = glfwCreateWindow(64, 64, "gpu benchmark", 0, 0);
		if (window == 0)
		{
			throw new IllegalStateException("OpenGL 4.5 is not available");
		}
		glfwMakeContextCurrent(window);
		glfwSwapInterval(0);
		GL.createCapabilities();

		String renderer = glGetString(GL_RENDERER);
		boolean software = renderer.contains("llvmpipe") || renderer.contains("softpipe") || renderer.contains("GDI");
		System.out.println("Renderer: " + renderer + (software ? " (software, not a GPU measurement)" : ""));
		if (software && full && !check)
		{
			throw new IllegalStateException("a full run needs a hardware GPU");
		}
		json.append("{\n  \"renderer\": \"").append(renderer)
			.append("\",\n  \"gl_version\": \"").append(glGetString(GL_VERSION))
			.append("\",\n  \"software_rendering\": ").append(software)
			.append(",\n  \"java\": \"").append(System.getProperty("java.version"))
			.append("\",\n  \"os\": \"").append(System.getProperty("os.name"))
			.append("\",\n  \"processors\": ").append(Runtime.getRuntime().availableProcessors())
			.append(",\n  \"mode\": \"").append(mode)
			.append("\",\n  \"baseline\": \"188cf9ea33a66a2e47582f8c0ff746c28b57e7a9\",\n  \"workloads\": [\n");

		glClipControl(GL_LOWER_LEFT, GL_ZERO_TO_ONE);
		SceneProgram.createTextures();
		SceneProgram.createColorTable(BRIGHTNESS);

		List<Workload> workloads = full ? List.of(
			new Workload("4k-default-distance", 3840, 2160, 2, 50, 2500),
			new Workload("4k-max-distance", 3840, 2160, 2, 90, 2500),
			new Workload("4k-max-distance-dense", 3840, 2160, 2, 90, 8000),
			new Workload("1080p-max-distance", 1920, 1080, 2, 90, 2500))
			: List.of(new Workload("smoke", software ? 480 : 3840, software ? 270 : 2160, 2, 90, software ? 400 : 2500));
		int rounds = check ? 1 : full ? 16 : 3;
		int frames = check ? 4 : full ? PATH : software ? 12 : 60;

		identical &= RegionChange.run(json, rounds, full, software, deadline);
		if (region)
		{
			workloads = List.of();
		}

		for (boolean persistent : region ? new boolean[0] : new boolean[]{true, false})
		{
			boolean ok = InterfaceUpload.survivesSession(persistent);
			checkGl();
			System.out.println("interface buffer, " + (persistent ? "persistent" : "fallback")
				+ ": resizes, restart and unfinished frames " + (ok ? "ok" : "WRONG PIXELS"));
			identical &= ok;
		}

		// each workload may use an equal share of the time that is left, uploads and screenshots count as two each
		int left = workloads.size() + 4;
		for (Workload w : workloads)
		{
			scene(w, rounds, frames, shareOf(left--));
		}
		int[][] sizes = software && !full ? new int[][]{{960, 540}} : new int[][]{{3840, 2160}, {1920, 1080}};
		for (int[] size : region ? new int[0][] : sizes)
		{
			upload(size[0], size[1], rounds, frames, shareOf(Math.max(1, left--)));
		}
		for (int[] size : sizes)
		{
			// after a region run the screenshots get a minute each
			long until = region ? System.nanoTime() + 60_000_000_000L : shareOf(Math.max(1, left--));
			screenshot(size[0], size[1], rounds, Math.min(frames, 40), until);
		}

		json.append("\n  ],\n  \"outputs_identical\": ").append(identical).append("\n}\n");
		Path file = outDir.resolve("gpu-" + mode + ".json");
		Files.write(file, json.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("\nWrote " + file + (identical ? "" : "\nWARNING: some candidates drew a different image, see above"));
		glfwTerminate();
		System.exit(0);
	}

	private static long shareOf(int parts)
	{
		return System.nanoTime() + (deadline - System.nanoTime()) / parts;
	}

	private static void scene(Workload w, int rounds, int frames, long until) throws IOException
	{
		int size = 23, offset = 5;
		SyntheticScene scene = new SyntheticScene(size, w.faces);
		IndirectZones indirect = new IndirectZones(scene.zones, offset);
		SceneProgram plain = new SceneProgram(false, false, false);
		SceneProgram fragment = new SceneProgram(false, true, false);
		SceneProgram table = new SceneProgram(false, true, true);
		SceneProgram plainIndirect = new SceneProgram(true, false, false);
		SceneProgram tableIndirect = new SceneProgram(true, true, true);
		SceneProgram[] programs = {plain, fragment, table, plainIndirect, tableIndirect, tableIndirect};

		int fbo = framebuffer(w.width, w.height, w.samples);
		int resolved = framebuffer(w.width, w.height, 0);
		int ubo = glGenBuffers();
		View[] path = new View[frames];
		int zones = 0;
		for (int i = 0; i < frames; ++i)
		{
			path[i] = new View(i, frames, w.width, w.height, size, offset, w.drawDistance);
			zones += path[i].visible.size();
		}
		System.out.printf("%n%s: %dx%d, %dx MSAA, %d faces in the scene, %d zones in view on average%n",
			w.name, w.width, w.height, w.samples, scene.totalFaces, zones / frames);

		checkGl();

		// draw the same views every way and compare the images with upstream's
		String[] differences = new String[SCENE_VARIANTS.length];
		int[][] reference = new int[4][];
		for (int v = 0; v < SCENE_VARIANTS.length; ++v)
		{
			long pixels = 0;
			int max = 0;
			for (int i = 0; i < reference.length; ++i)
			{
				View view = path[frames * i / reference.length];
				prepare(programs[v], view, fbo, ubo, w);
				submit(v, scene, indirect, view, offset);
				resolve(fbo, resolved, w);
				int[] image = readPixels(resolved, w);
				if (v == 0)
				{
					reference[i] = image;
				}
				for (int p = 0; p < image.length; ++p)
				{
					if (image[p] != reference[i][p])
					{
						++pixels;
						max = Math.max(max, delta(image[p], reference[i][p]));
					}
				}
				if (i == 0 && (v == 0 || v == SCENE_VARIANTS.length - 1))
				{
					Png.write(outDir.resolve(w.name + (v == 0 ? "-upstream.png" : "-candidate.png")), w.width, w.height, image);
				}
			}
			identical &= pixels == 0;
			differences[v] = "\"different_pixels\": " + pixels + ", \"largest_channel_difference\": " + max;
			if (pixels > 0)
			{
				System.out.println("  " + SCENE_VARIANTS[v] + ": " + pixels + " of " + 4L * w.width * w.height
					+ " pixels differ from upstream, by at most " + max + " of 255");
			}
		}
		checkGl();

		Results results = new Results(SCENE_VARIANTS);
		Random random = new Random(3);
		for (int round = 0; round < rounds && (round < 3 || System.nanoTime() < until); ++round)
		{
			for (int v : shuffled(SCENE_VARIANTS.length, random))
			{
				int warmup = Math.max(4, frames / 8);
				FrameTimer timer = new FrameTimer(warmup, frames);
				for (int f = -warmup; f < frames; ++f)
				{
					View view = path[Math.floorMod(f, frames)];
					prepare(programs[v], view, fbo, ubo, w);
					timer.begin();
					submit(v, scene, indirect, view, offset);
					timer.end();
					resolve(fbo, resolved, w);
					timer.frameDone();
				}
				results.add(v, timer.finish());
			}
		}
		checkGl();
		results.report(w.name, String.format("\"width\": %d, \"height\": %d, \"msaa\": %d, \"faces_per_zone\": %d, \"mean_zones_in_view\": %d, \"frames_per_block\": %d",
			w.width, w.height, w.samples, w.faces, zones / frames, frames), differences);

		scene.free();
		indirect.free();
		for (SceneProgram p : new SceneProgram[]{plain, fragment, table, plainIndirect, tableIndirect})
		{
			glDeleteProgram(p.id);
		}
		glDeleteBuffers(ubo);
		deleteFramebuffer(fbo);
		deleteFramebuffer(resolved);
	}

	/** Per-frame state of GpuPlugin.preSceneDrawToplevel, the same for every variant and not timed. */
	static void prepare(SceneProgram program, View view, int fbo, int ubo, Workload w)
	{
		glBindBuffer(GL_UNIFORM_BUFFER, ubo);
		glBufferData(GL_UNIFORM_BUFFER, new float[]{view.yaw, view.pitch, view.x, view.y, view.z}, GL_DYNAMIC_DRAW);
		glBindBuffer(GL_UNIFORM_BUFFER, 0);
		glBindBufferBase(GL_UNIFORM_BUFFER, 0, ubo);
		glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fbo);
		glViewport(0, 0, w.width, w.height);
		program.use(view, BRIGHTNESS);
		glEnable(GL_CULL_FACE);
		glEnable(GL_BLEND);
		glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE);
		glDepthFunc(GL_GREATER);
		glEnable(GL_DEPTH_TEST);
		glClearColor(0.45f, 0.55f, 0.7f, 1f);
		glClearDepth(0d);
		glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
	}

	/** The timed part: draw the opaque zones. */
	private static void submit(int variant, SyntheticScene scene, IndirectZones indirect, View view, int offset)
	{
		List<int[]> visible = variant == 5 ? view.nearestFirst : view.visible;
		if (variant < 3)
		{
			for (int i = 0; i < visible.size(); ++i) // NOPMD: ForLoopCanBeForeach
			{
				int[] z = visible.get(i);
				scene.zones[z[0]][z[1]].renderOpaque(z[0] - offset, z[1] - offset, 0, 0, 3, scene.hiddenRoofs);
			}
			return;
		}
		indirect.begin();
		for (int i = 0; i < visible.size(); ++i) // NOPMD: ForLoopCanBeForeach
		{
			int[] z = visible.get(i);
			indirect.add(z[0], z[1], 0, 0, 3, scene.hiddenRoofs);
		}
		indirect.draw();
	}

	static void resolve(int from, int to, Workload w)
	{
		glDisable(GL_BLEND);
		glDisable(GL_CULL_FACE);
		glDisable(GL_DEPTH_TEST);
		glBindFramebuffer(GL_READ_FRAMEBUFFER, from);
		glBindFramebuffer(GL_DRAW_FRAMEBUFFER, to);
		glBlitFramebuffer(0, 0, w.width, w.height, 0, 0, w.width, w.height, GL_COLOR_BUFFER_BIT, GL_NEAREST);
	}

	private static void upload(int width, int height, int rounds, int frames, long until)
	{
		System.out.printf("%ninterface upload, %dx%d%n", width, height);
		InterfaceUpload[] uploads = {
			new InterfaceUpload.Upstream(width, height),
			new InterfaceUpload.Plugin(width, height, true),
			new InterfaceUpload.Plugin(width, height, false)};
		int[] pixels = new int[width * height];
		Random random = new Random(5);
		for (int i = 0; i < pixels.length; ++i)
		{
			pixels[i] = random.nextInt();
		}

		String[] differences = new String[uploads.length];
		for (int v = 0; v < uploads.length; ++v)
		{
			boolean same = true;
			for (int i = 0; i < 5; ++i)
			{
				pixels[i * 7] = random.nextInt();
				uploads[v].upload(pixels);
				same &= Arrays.equals(pixels, uploads[v].read());
			}
			identical &= same;
			differences[v] = "\"texture_matches\": " + same;
			if (!same)
			{
				System.out.println("  " + UPLOAD_VARIANTS[v] + ": the texture does not match the pixels");
			}
		}

		Results results = new Results(UPLOAD_VARIANTS);
		for (int round = 0; round < rounds && (round < 3 || System.nanoTime() < until); ++round)
		{
			for (int v : shuffled(uploads.length, random))
			{
				int warmup = Math.max(4, frames / 8);
				FrameTimer timer = new FrameTimer(warmup, frames);
				for (int f = 0; f < warmup + frames; ++f)
				{
					// the client redraws its interface before every upload
					Arrays.fill(pixels, (f % height) * width, (f % height + 1) * width, f);
					timer.begin();
					uploads[v].upload(pixels);
					timer.end();
					timer.frameDone();
				}
				results.add(v, timer.finish());
			}
		}
		checkGl();
		results.report("interface-upload-" + width + "x" + height,
			String.format("\"width\": %d, \"height\": %d, \"frames_per_block\": %d", width, height, frames), differences);
		for (InterfaceUpload u : uploads)
		{
			u.free();
		}
	}

	/** One frame here is a frame with a screenshot and a few frames after it. */
	private static void screenshot(int width, int height, int rounds, int frames, long until)
	{
		System.out.printf("%nscreenshot, %dx%d%n", width, height);
		int fbo = framebuffer(width, height, 0);
		glBindFramebuffer(GL_FRAMEBUFFER, fbo);
		boolean same = Screenshots.matchUpstream(width, height);
		checkGl();
		identical &= same;
		if (!same)
		{
			System.out.println("  deferred: the images do not match upstream's");
		}

		Screenshots[] variants = {new Screenshots.Upstream(), new Screenshots.Plugin()};
		Results results = new Results(SCREENSHOT_VARIANTS);
		Random random = new Random(7);
		for (int round = 0; round < rounds && (round < 3 || System.nanoTime() < until); ++round)
		{
			for (int v : shuffled(variants.length, random))
			{
				FrameTimer timer = new FrameTimer(2, frames);
				for (int f = 0; f < 2 + frames; ++f)
				{
					timer.begin();
					Screenshots.draw(width, height, f);
					variants[v].read(width, height);
					for (int later = 0; later < Screenshots.LATER_FRAMES; ++later)
					{
						Screenshots.draw(width, height, f + later);
						glFlush();
						variants[v].update();
					}
					timer.end();
					timer.frameDone();
					variants[v].finish();
				}
				results.add(v, timer.finish());
			}
		}
		checkGl();
		results.report("screenshot-" + width + "x" + height,
			String.format("\"width\": %d, \"height\": %d, \"frames_per_block\": %d", width, height, frames),
			new String[]{"\"images_match\": true", "\"images_match\": " + same});
		deleteFramebuffer(fbo);
	}

	static List<Integer> shuffled(int n, Random random)
	{
		List<Integer> order = new ArrayList<>();
		for (int i = 0; i < n; ++i)
		{
			order.add(i);
		}
		Collections.shuffle(order, random);
		return order;
	}

	static int framebuffer(int width, int height, int samples)
	{
		int fbo = glGenFramebuffers();
		glBindFramebuffer(GL_FRAMEBUFFER, fbo);
		int color = glGenRenderbuffers();
		glBindRenderbuffer(GL_RENDERBUFFER, color);
		glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_RGBA, width, height);
		glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, color);
		int depth = glGenRenderbuffers();
		glBindRenderbuffer(GL_RENDERBUFFER, depth);
		glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH_COMPONENT32F, width, height);
		glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, depth);
		if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE)
		{
			throw new IllegalStateException("framebuffer is incomplete");
		}
		glBindFramebuffer(GL_FRAMEBUFFER, 0);
		return fbo;
	}

	static void deleteFramebuffer(int fbo)
	{
		glBindFramebuffer(GL_FRAMEBUFFER, fbo);
		for (int attachment : new int[]{GL_COLOR_ATTACHMENT0, GL_DEPTH_ATTACHMENT})
		{
			glDeleteRenderbuffers(glGetFramebufferAttachmentParameteri(GL_FRAMEBUFFER, attachment, GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME));
		}
		glBindFramebuffer(GL_FRAMEBUFFER, 0);
		glDeleteFramebuffers(fbo);
	}

	/** Top row first, as 0xAABBGGRR. */
	static int[] readPixels(int fbo, Workload w)
	{
		ByteBuffer buf = BufferUtils.createByteBuffer(w.width * w.height * 4);
		glBindFramebuffer(GL_READ_FRAMEBUFFER, fbo);
		glReadPixels(0, 0, w.width, w.height, GL_RGBA, GL_UNSIGNED_BYTE, buf);
		int[] out = new int[w.width * w.height];
		for (int y = 0; y < w.height; ++y)
		{
			buf.asIntBuffer().position((w.height - 1 - y) * w.width).get(out, y * w.width, w.width);
		}
		return out;
	}

	private static int delta(int a, int b)
	{
		int max = 0;
		for (int s = 0; s < 32; s += 8)
		{
			max = Math.max(max, Math.abs((a >> s & 0xff) - (b >> s & 0xff)));
		}
		return max;
	}

	static void checkGl()
	{
		int err = glGetError();
		if (err != GL_NO_ERROR)
		{
			throw new IllegalStateException("OpenGL error " + err);
		}
	}

	/** Block medians per variant and round, compared with upstream's block of the same round. */
	static class Results
	{
		private final String[] names;
		private final Map<Integer, List<double[][]>> blocks = new LinkedHashMap<>();

		Results(String[] names)
		{
			this.names = names;
			for (int v = 0; v < names.length; ++v)
			{
				blocks.put(v, new ArrayList<>());
			}
		}

		void add(int variant, double[][] samples)
		{
			for (double[] s : samples)
			{
				Arrays.sort(s);
			}
			blocks.get(variant).add(samples);
		}

		void report(String workload, String settings, String[] differences)
		{
			PrintStream out = System.out;
			int rounds = blocks.get(0).size();
			if (json.charAt(json.length() - 2) != '[')
			{
				json.append(",\n");
			}
			json.append("    {\"name\": \"").append(workload).append("\", ").append(settings)
				.append(", \"rounds\": ").append(rounds).append(", \"variants\": [\n");
			out.printf("  %d rounds. Median ms, and speedup over upstream with a 95%% interval%n", rounds);
			out.printf("  %-34s %-31s %-31s %s%n", "", "GPU", "CPU submit", "whole frame");
			for (int v = 0; v < names.length; ++v)
			{
				json.append("      {\"name\": \"").append(names[v]).append("\", ").append(differences[v]);
				StringBuilder line = new StringBuilder();
				for (int m = 0; m < METRICS.length; ++m)
				{
					double[] medians = new double[rounds], p99 = new double[rounds], ratio = new double[rounds];
					for (int r = 0; r < rounds; ++r)
					{
						double[] s = blocks.get(v).get(r)[m];
						medians[r] = at(s, 0.5);
						p99[r] = at(s, 0.99);
						// timers can read zero under software rendering
						ratio[r] = Math.log(Math.max(1e-6, at(blocks.get(0).get(r)[m], 0.5)) / Math.max(1e-6, medians[r]));
					}
					double[] ci = interval(ratio);
					double median = median(medians);
					line.append(String.format("%-32s", v == 0 ? String.format("%.3f", median)
						: String.format("%.3f  %.2fx (%.2f to %.2f)", median, ci[0], ci[1], ci[2])));
					json.append(String.format(", \"%s\": {\"median\": %.5f, \"p99\": %.5f, \"speedup\": %.4f, \"low\": %.4f, \"high\": %.4f, \"block_medians\": %s}",
						METRICS[m], median, median(p99), ci[0], ci[1], ci[2], Arrays.toString(round(medians))));
				}
				json.append(v == names.length - 1 ? "}\n" : "},\n");
				out.printf("  %-34s %s%n", names[v], line);
			}
			json.append("    ]}");
		}

		private static double at(double[] sorted, double q)
		{
			return sorted[(int) Math.min(sorted.length - 1, Math.floor(q * sorted.length))];
		}

		static double median(double[] values)
		{
			double[] s = values.clone();
			Arrays.sort(s);
			return (s[(s.length - 1) / 2] + s[s.length / 2]) / 2;
		}

		private static double[] round(double[] values)
		{
			return Arrays.stream(values).map(d -> Math.round(d * 1e5) / 1e5).toArray();
		}

		/** Geometric mean of the per-round speedups with a 95% t interval. */
		static double[] interval(double[] logs)
		{
			double[] t = {0, 12.71, 4.30, 3.18, 2.78, 2.57, 2.45, 2.36, 2.31, 2.26, 2.23, 2.20, 2.18, 2.16, 2.14, 2.13};
			int n = logs.length;
			double mean = Arrays.stream(logs).average().orElse(0);
			double var = Arrays.stream(logs).map(d -> (d - mean) * (d - mean)).sum() / Math.max(1, n - 1);
			double half = t[Math.min(n - 1, t.length - 1)] * Math.sqrt(var / n);
			return new double[]{Math.exp(mean), Math.exp(mean - half), Math.exp(mean + half)};
		}
	}
}
