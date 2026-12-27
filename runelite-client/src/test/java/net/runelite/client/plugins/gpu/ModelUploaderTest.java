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
package net.runelite.client.plugins.gpu;

import java.lang.reflect.Proxy;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.runelite.api.Model;
import net.runelite.api.Projection;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Checks that {@link ModelUploader} writes exactly the same vertices, in the same order, as the
 * reference implementation for randomly generated models.
 */
public class ModelUploaderTest
{
	private static final int CAMERA_X = 6400, CAMERA_Y = -800, CAMERA_Z = 6400;
	private static final int BUFFER_SIZE = 10_000 * 3 * (VAO.VERT_SIZE >> 2);

	private final Random random = new Random(42);
	private final ModelUploader uploader = new ModelUploader();
	private final ReferenceModelUploader reference = new ReferenceModelUploader();
	private final GpuPlugin.RenderThread rt = new GpuPlugin.RenderThread();

	private final IntBuffer opaque = GpuIntBuffer.allocateDirect(BUFFER_SIZE);
	private final IntBuffer alpha = GpuIntBuffer.allocateDirect(BUFFER_SIZE);
	private final IntBuffer refOpaque = GpuIntBuffer.allocateDirect(BUFFER_SIZE);
	private final IntBuffer refAlpha = GpuIntBuffer.allocateDirect(BUFFER_SIZE);

	@Test
	public void testUploadTempModel()
	{
		for (int i = 0; i < 300; ++i)
		{
			// models larger than the staging buffer are allowed here
			compareTemp(randomModel(i % 20 == 0 ? 9000 : 1 + random.nextInt(800)));
		}
	}

	@Test
	public void testUploadSortedModel()
	{
		boolean anyAlpha = false;
		for (int i = 0; i < 600; ++i)
		{
			boolean prioritySort = i % 2 == 0;
			// more than 4000 faces in one priority isn't supported when sorting by priority
			Model model = randomModel(i % 20 == 1 ? 9000 : 1 + random.nextInt(prioritySort ? 3900 : 800));
			// place some around the camera, so that they have vertices behind the near plane
			compareSorted(model, i % 8 < 2 ? 100 : 3000, prioritySort);
			anyAlpha |= alpha.limit() > 0;
		}
		assertTrue(anyAlpha);
	}

	@Test
	public void testUploadQueue()
	{
		IntBuffer queued = GpuIntBuffer.allocateDirect(BUFFER_SIZE * 20);
		IntBuffer direct = GpuIntBuffer.allocateDirect(BUFFER_SIZE * 20);
		ModelUploadQueue queue = new ModelUploadQueue(3);
		try
		{
			for (int frame = 0; frame < 30; ++frame)
			{
				queued.clear();
				direct.clear();
				// from no models at all to several batches
				for (int i = 0; i < frame * 5; ++i)
				{
					Model model = randomModel(1 + random.nextInt(900));
					int orientation = random.nextInt(2048), x = random.nextInt(12800), z = random.nextInt(12800);
					reference.uploadTempModel(model, orientation, x, 0, z, CAMERA_X, CAMERA_Y, CAMERA_Z, direct);
					queue.add(model, orientation, x, 0, z, CAMERA_X, CAMERA_Y, CAMERA_Z, queued);
					assertEquals(direct.position(), queued.position());
					// the client may reuse the arrays right after
					scramble(model);
				}
				queue.finish();
				assertEquals(direct.flip(), queued.flip());
			}
		}
		finally
		{
			queue.shutdown();
		}
	}

	@Test
	public void testUploadQueueWorkers()
	{
		assertEquals(0, ModelUploadQueue.numWorkers(1, 3));
		assertEquals(0, ModelUploadQueue.numWorkers(4, 3));
		assertEquals(1, ModelUploadQueue.numWorkers(5, 3));
		assertEquals(3, ModelUploadQueue.numWorkers(8, 3));
		assertEquals(0, ModelUploadQueue.numWorkers(8, 0));
	}

	@Test
	public void testUploadQueueAccept()
	{
		ModelUploadQueue queue = new ModelUploadQueue(1);
		try
		{
			Model model = randomModel(ModelUploadQueue.MIN_FRAME_FACES / 2);
			assertFalse(queue.accept(model));
			queue.finish();
			// the last frame was too small
			assertFalse(queue.accept(model));
			assertFalse(queue.accept(model));
			queue.finish();
			assertTrue(queue.accept(model));
			queue.finish();
			assertFalse(queue.accept(model));
		}
		finally
		{
			queue.shutdown();
		}
	}

	private static void scramble(Model model)
	{
		Arrays.fill(model.getVerticesX(), 1e9f);
		Arrays.fill(model.getVerticesY(), 1e9f);
		Arrays.fill(model.getVerticesZ(), 1e9f);
		for (int[] a : new int[][]{model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3(),
			model.getFaceColors1(), model.getFaceColors2(), model.getFaceColors3(),
			model.getTexIndices1(), model.getTexIndices2(), model.getTexIndices3()})
		{
			Arrays.fill(a, -2);
		}
		for (byte[] a : new byte[][]{model.getFaceTransparencies(), model.getFaceBias(), model.getTextureFaces()})
		{
			if (a != null)
			{
				Arrays.fill(a, (byte) 77);
			}
		}
		if (model.getFaceTextures() != null)
		{
			Arrays.fill(model.getFaceTextures(), (short) 77);
		}
	}

	private void compareTemp(Model model)
	{
		int orientation = random.nextInt(2048), x = random.nextInt(12800), z = random.nextInt(12800);
		clear();
		int refLen = reference.uploadTempModel(model, orientation, x, 0, z, CAMERA_X, CAMERA_Y, CAMERA_Z, refOpaque);
		int len = uploader.uploadTempModel(model, orientation, x, 0, z, CAMERA_X, CAMERA_Y, CAMERA_Z, opaque);
		assertEquals(refLen, len);
		assertSame();
	}

	private void compareSorted(Model model, int range, boolean prioritySort)
	{
		int orientation = random.nextInt(4) == 0 ? 0 : random.nextInt(2048);
		int x = CAMERA_X + random.nextInt(range * 2) - range;
		int y = range < 1000 ? CAMERA_Y : 0;
		int z = CAMERA_Z + random.nextInt(range * 2) - range;
		Projection projection = projection(random.nextDouble() * 1.2, random.nextDouble() * Math.PI * 2);
		clear();
		reference.uploadSortedModel(rt, projection, model, orientation, x, y, z, CAMERA_X, CAMERA_Y, CAMERA_Z, refOpaque, refAlpha, prioritySort);
		uploader.uploadSortedModel(rt, projection, model, orientation, x, y, z, CAMERA_X, CAMERA_Y, CAMERA_Z, opaque, alpha, prioritySort);
		assertSame();
	}

	private void clear()
	{
		opaque.clear();
		alpha.clear();
		refOpaque.clear();
		refAlpha.clear();
	}

	private void assertSame()
	{
		assertEquals(refOpaque.flip(), opaque.flip());
		assertEquals(refAlpha.flip(), alpha.flip());
	}

	private Model randomModel(int faces)
	{
		int vertices = 3 + random.nextInt(1000);
		boolean textured = random.nextBoolean();
		Map<String, Object> m = new HashMap<>();
		m.put("getVerticesCount", vertices);
		m.put("getVerticesX", floats(vertices));
		m.put("getVerticesY", floats(vertices));
		m.put("getVerticesZ", floats(vertices));
		m.put("getFaceCount", faces);
		m.put("getFaceIndices1", ints(faces, vertices));
		m.put("getFaceIndices2", ints(faces, vertices));
		m.put("getFaceIndices3", ints(faces, vertices));
		m.put("getFaceColors1", ints(faces, 65536));
		m.put("getFaceColors2", ints(faces, 65536));
		int[] colors3 = ints(faces, 65536);
		short[] textures = new short[faces];
		byte[] textureFaces = new byte[faces];
		for (int i = 0; i < faces; ++i)
		{
			int kind = random.nextInt(10);
			colors3[i] = kind == 0 ? -2 : kind < 3 ? -1 : colors3[i];
			textures[i] = (short) (random.nextInt(4) == 0 ? random.nextInt(100) : -1);
			textureFaces[i] = (byte) (random.nextBoolean() ? random.nextInt(8) : -1);
		}
		m.put("getFaceColors3", colors3);
		m.put("getFaceTextures", textured ? textures : null);
		m.put("getTextureFaces", textured && random.nextInt(4) > 0 ? textureFaces : null);
		m.put("getTexIndices1", ints(8, vertices));
		m.put("getTexIndices2", ints(8, vertices));
		m.put("getTexIndices3", ints(8, vertices));
		m.put("getFaceTransparencies", random.nextBoolean() ? bytes(faces, 256) : null);
		m.put("getFaceRenderPriorities", random.nextInt(4) > 0 ? bytes(faces, 12) : null);
		m.put("getFaceBias", random.nextBoolean() ? bytes(faces, 13) : null);
		m.put("getTransparency", (byte) (random.nextInt(3) == 0 ? random.nextInt(256) : 0));
		m.put("getOverrideAmount", (byte) (random.nextInt(3) == 0 ? random.nextInt(128) : 0));
		m.put("getOverrideHue", (byte) (random.nextInt(65) - 1));
		m.put("getOverrideSaturation", (byte) (random.nextInt(9) - 1));
		m.put("getOverrideLuminance", (byte) (random.nextInt(128) - 1));
		// vertices are within +-100 on each axis
		m.put("getRadius", 180);
		m.put("getDiameter", 361);
		return (Model) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Model.class}, (proxy, method, args) ->
		{
			if (!m.containsKey(method.getName()))
			{
				throw new UnsupportedOperationException(method.getName());
			}
			return m.get(method.getName());
		});
	}

	private float[] floats(int len)
	{
		float[] f = new float[len];
		for (int i = 0; i < len; ++i)
		{
			f[i] = random.nextInt(201) - 100;
		}
		return f;
	}

	private int[] ints(int len, int bound)
	{
		return random.ints(len, 0, bound).toArray();
	}

	private byte[] bytes(int len, int bound)
	{
		byte[] b = new byte[len];
		for (int i = 0; i < len; ++i)
		{
			b[i] = (byte) (random.nextInt(3) == 0 ? random.nextInt(bound) : 0);
		}
		return b;
	}

	private static Projection projection(double pitch, double yaw)
	{
		final float pitchSin = (float) Math.sin(pitch), pitchCos = (float) Math.cos(pitch);
		final float yawSin = (float) Math.sin(yaw), yawCos = (float) Math.cos(yaw);
		return new Projection()
		{
			@Override
			public float[] project(float x, float y, float z)
			{
				return project(x, y, z, new float[3]);
			}

			@Override
			public float[] project(float x, float y, float z, float[] out)
			{
				x -= CAMERA_X;
				y -= CAMERA_Y;
				z -= CAMERA_Z;
				float viewX = x * yawCos + z * yawSin;
				float depth = z * yawCos - x * yawSin;
				out[0] = viewX;
				out[1] = y * pitchCos - depth * pitchSin;
				out[2] = y * pitchSin + depth * pitchCos;
				return out;
			}
		};
	}
}
