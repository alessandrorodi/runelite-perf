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

import static org.lwjgl.opengl.GL33C.*;

/**
 * Times frames on the CPU and, through timer queries, on the GPU. At most two frames are in flight, so
 * a query is only read once its frame has finished and reading it never stalls the pipeline.
 */
class FrameTimer
{
	private static final int IN_FLIGHT = 2;

	private final int[] queries = new int[IN_FLIGHT];
	private final long[] fences = new long[IN_FLIGHT];
	private final double[] cpu, gpu, wall;
	private final int warmup;
	private int frame;
	private long submitStart, lastEnd;

	FrameTimer(int warmup, int frames)
	{
		this.warmup = warmup;
		cpu = new double[frames];
		gpu = new double[frames];
		wall = new double[frames];
		glGenQueries(queries);
	}

	void begin()
	{
		glBeginQuery(GL_TIME_ELAPSED, queries[frame % IN_FLIGHT]);
		submitStart = System.nanoTime();
	}

	void end()
	{
		long now = System.nanoTime();
		glEndQuery(GL_TIME_ELAPSED);
		if (frame >= warmup)
		{
			cpu[frame - warmup] = (now - submitStart) / 1e6;
		}
	}

	/** Call once per frame after everything has been submitted. */
	void frameDone()
	{
		fences[frame % IN_FLIGHT] = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
		glFlush();
		long now = System.nanoTime();
		if (frame >= warmup)
		{
			wall[frame - warmup] = (now - lastEnd) / 1e6;
		}
		lastEnd = now;
		++frame;
		collect(frame - IN_FLIGHT);
	}

	private void collect(int f)
	{
		if (f < 0)
		{
			return;
		}
		int slot = f % IN_FLIGHT;
		while (glClientWaitSync(fences[slot], GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L) == GL_TIMEOUT_EXPIRED)
		{
			continue;
		}
		glDeleteSync(fences[slot]);
		long nanos = glGetQueryObjecti64(queries[slot], GL_QUERY_RESULT);
		if (f >= warmup)
		{
			gpu[f - warmup] = nanos / 1e6;
		}
	}

	double[][] finish()
	{
		for (int f = frame - IN_FLIGHT + 1; f < frame; ++f)
		{
			collect(f);
		}
		glDeleteQueries(queries);
		return new double[][]{gpu, cpu, wall};
	}
}
