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

import java.nio.IntBuffer;
import java.util.Set;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL44C.*;

/**
 * Candidate: draws every opaque zone with a single glMultiDrawArraysIndirect. All zones share one
 * vertex buffer, and the zone offset, a uniform upstream, becomes a per-instance attribute that each
 * command picks through its base instance.
 */
class IndirectZones
{
	static final int BASE_LOCATION = 3;
	private static final int COMMAND_INTS = 4;
	private static final int MAX_COMMANDS = 16384;

	private final Zone[][] zones;
	private final int[][] firstVertex;
	private final int vao, vertices, bases, commands;
	private final int[] command = new int[MAX_COMMANDS * COMMAND_INTS];
	private final IntBuffer upload = BufferUtils.createIntBuffer(command.length);
	private int pos;

	IndirectZones(Zone[][] zones, int offset)
	{
		this.zones = zones;
		int size = zones.length;
		firstVertex = new int[size][size];

		long total = 0;
		IntBuffer base = BufferUtils.createIntBuffer(size * size * 3);
		for (int x = 0; x < size; ++x)
		{
			for (int z = 0; z < size; ++z)
			{
				firstVertex[x][z] = (int) total;
				total += zones[x][z].bufLen;
				base.put((x - offset) << 10).put(0).put((z - offset) << 10);
			}
		}
		base.flip();

		vertices = glGenBuffers();
		glBindBuffer(GL_COPY_WRITE_BUFFER, vertices);
		glBufferStorage(GL_COPY_WRITE_BUFFER, total * Zone.VERT_SIZE, 0);
		for (int x = 0; x < size; ++x)
		{
			for (int z = 0; z < size; ++z)
			{
				glBindBuffer(GL_COPY_READ_BUFFER, zones[x][z].vboO.bufId);
				glCopyBufferSubData(GL_COPY_READ_BUFFER, GL_COPY_WRITE_BUFFER, 0,
					(long) firstVertex[x][z] * Zone.VERT_SIZE, (long) zones[x][z].bufLen * Zone.VERT_SIZE);
			}
		}
		glBindBuffer(GL_COPY_READ_BUFFER, 0);
		glBindBuffer(GL_COPY_WRITE_BUFFER, 0);

		bases = glGenBuffers();
		commands = glGenBuffers();
		vao = glGenVertexArrays();
		glBindVertexArray(vao);
		glBindBuffer(GL_ARRAY_BUFFER, vertices);
		glEnableVertexAttribArray(0);
		glVertexAttribPointer(0, 4, GL_SHORT, false, Zone.VERT_SIZE, 0);
		glEnableVertexAttribArray(1);
		glVertexAttribIPointer(1, 1, GL_INT, Zone.VERT_SIZE, 8);
		glEnableVertexAttribArray(2);
		glVertexAttribIPointer(2, 4, GL_SHORT, Zone.VERT_SIZE, 12);
		glBindBuffer(GL_ARRAY_BUFFER, bases);
		glBufferData(GL_ARRAY_BUFFER, base, GL_STATIC_DRAW);
		glEnableVertexAttribArray(BASE_LOCATION);
		glVertexAttribIPointer(BASE_LOCATION, 3, GL_INT, 12, 0);
		glVertexAttribDivisor(BASE_LOCATION, 1);
		glBindVertexArray(0);
		glBindBuffer(GL_ARRAY_BUFFER, 0);
	}

	void free()
	{
		glDeleteVertexArrays(vao);
		glDeleteBuffers(vertices);
		glDeleteBuffers(bases);
		glDeleteBuffers(commands);
	}

	void begin()
	{
		pos = 0;
	}

	/** Queues the same vertex ranges that {@link Zone#renderOpaque} draws. */
	void add(int x, int z, int minLevel, int currentLevel, int maxLevel, Set<Integer> hiddenRoofIds)
	{
		Zone zone = zones[x][z];
		int first = firstVertex[x][z];
		int instance = x * zones.length + z;
		int merge = pos; // ranges merge within a zone only

		for (int level = minLevel; level <= maxLevel; ++level)
		{
			int[] rids = zone.rids[level];
			int start = level == 0 ? 0 : zone.levelOffsets[level - 1];
			int end = zone.levelOffsets[level];

			if (rids.length == 0 || hiddenRoofIds.isEmpty() || level <= currentLevel)
			{
				push(first, start, end, instance, merge);
				continue;
			}

			int[] roofStart = zone.roofStart[level];
			int[] roofEnd = zone.roofEnd[level];
			for (int i = 0; i < rids.length; ++i)
			{
				if (rids[i] > 0)
				{
					if (!hiddenRoofIds.contains(rids[i]))
					{
						push(first, roofStart[i], roofEnd[i], instance, merge);
					}
					start = roofEnd[i];
				}
			}
			push(first, start, end, instance, merge);
		}
	}

	private void push(int first, int start, int end, int instance, int merge)
	{
		if (start == end)
		{
			return;
		}
		start = first + start / (Zone.VERT_SIZE >> 2);
		end = first + end / (Zone.VERT_SIZE >> 2);
		if (pos > merge && command[pos - 2] + command[pos - 4] == start)
		{
			command[pos - 4] += end - start;
			return;
		}
		command[pos] = end - start; // vertex count
		command[pos + 1] = 1; // instance count
		command[pos + 2] = start; // first vertex
		command[pos + 3] = instance; // base instance
		pos += COMMAND_INTS;
	}

	void draw()
	{
		if (pos == 0)
		{
			return;
		}
		upload.clear();
		upload.put(command, 0, pos).flip();
		glBindVertexArray(vao);
		glBindBuffer(GL_DRAW_INDIRECT_BUFFER, commands);
		glBufferData(GL_DRAW_INDIRECT_BUFFER, upload, GL_STREAM_DRAW);
		glMultiDrawArraysIndirect(GL_TRIANGLES, 0L, pos / COMMAND_INTS, 0);
		glBindBuffer(GL_DRAW_INDIRECT_BUFFER, 0);
	}

	int drawCount()
	{
		return pos / COMMAND_INTS;
	}
}
