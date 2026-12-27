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

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Model;

/**
 * Uploads unsorted models on worker threads. The model is copied, and the space for its vertices is
 * reserved, by the caller, so the resulting buffer is the same as if each model was uploaded directly.
 */
@Slf4j
class ModelUploadQueue
{
	// faces to collect before handing them to a worker, so that waking one up is worth it
	private static final int BATCH_FACES = 8192;

	// Below this many faces per frame the copying and the extra cpu time aren't worth it
	static final int MIN_FRAME_FACES = 100_000;

	private static final class Entry
	{
		final ModelCopy model = new ModelCopy();
		int orientation;
		int x, y, z;
		int cameraX, cameraY, cameraZ;
		IntBuffer buffer;
	}

	private static final class Batch
	{
		final List<Entry> entries = new ArrayList<>();
		int size;
		int faces;
	}

	private final ExecutorService executor;
	private final ThreadLocal<ModelUploader> uploaders = ThreadLocal.withInitial(ModelUploader::new);

	private final List<Batch> batches = new ArrayList<>();
	private final List<FutureTask<?>> tasks = new ArrayList<>();
	private int frameFaces, lastFrameFaces;
	private int numBatches; // batches in use, the last one is still being filled

	/**
	 * The number of workers which leaves a core for the client thread and for each render thread. Workers
	 * competing with those for a core can make uploads slower than not having a queue.
	 */
	static int numWorkers(int cpus, int renderThreads)
	{
		return Math.max(0, Math.min(renderThreads, cpus - 1 - renderThreads));
	}

	ModelUploadQueue(int threads)
	{
		executor = Executors.newFixedThreadPool(threads, r ->
		{
			Thread t = new Thread(r, "gpu-model-upload");
			t.setDaemon(true);
			return t;
		});
	}

	/**
	 * Whether to queue the model, or to upload it directly. Has to be called once for each model, as it
	 * is based on the number of faces in the last frame.
	 */
	boolean accept(Model model)
	{
		frameFaces += model.getFaceCount();
		return lastFrameFaces >= MIN_FRAME_FACES && model.getVerticesCount() <= ModelUploader.MAX_VERTEX_COUNT;
	}

	/**
	 * Queue a model to be written at the current position of the buffer, and advance it
	 */
	void add(Model model, int orientation, int x, int y, int z, int cameraX, int cameraY, int cameraZ, IntBuffer buffer)
	{
		if (numBatches == tasks.size())
		{
			if (numBatches == batches.size())
			{
				batches.add(new Batch());
			}
			++numBatches;
		}

		Batch batch = batches.get(numBatches - 1);
		if (batch.size == batch.entries.size())
		{
			batch.entries.add(new Entry());
		}

		Entry e = batch.entries.get(batch.size);
		e.model.copy(model);
		e.orientation = orientation;
		e.x = x;
		e.y = y;
		e.z = z;
		e.cameraX = cameraX;
		e.cameraY = cameraY;
		e.cameraZ = cameraZ;

		int start = buffer.position();
		int end = start + e.model.visibleFaceCount() * 3 * (VAO.VERT_SIZE >> 2);
		e.buffer = buffer.duplicate();
		e.buffer.limit(end);
		buffer.position(end);

		++batch.size;
		batch.faces += e.model.faceCount;
		if (batch.faces >= BATCH_FACES)
		{
			submit(batch, true);
		}
	}

	private void submit(Batch batch, boolean async)
	{
		FutureTask<?> task = new FutureTask<>(() -> upload(batch), null);
		tasks.add(task);
		if (async)
		{
			executor.execute(task);
		}
	}

	private void upload(Batch batch)
	{
		ModelUploader uploader = uploaders.get();
		for (int i = 0; i < batch.size; ++i)
		{
			Entry e = batch.entries.get(i);
			try
			{
				uploader.uploadTempModel(e.model, e.orientation, e.x, e.y, e.z, e.cameraX, e.cameraY, e.cameraZ, e.buffer);
			}
			catch (Exception ex)
			{
				log.debug("error uploading model", ex);
				// the space is already part of a draw, so it has to be filled
				while (e.buffer.hasRemaining())
				{
					e.buffer.put(0);
				}
			}
			e.buffer = null;
		}
	}

	/**
	 * Complete all queued uploads of the frame. This has to be called before the buffers are unmapped.
	 */
	void finish()
	{
		lastFrameFaces = frameFaces;
		frameFaces = 0;

		if (numBatches > tasks.size())
		{
			submit(batches.get(numBatches - 1), false);
		}

		// help with the batches which haven't been started, from the end as the workers start at the front
		for (int i = tasks.size() - 1; i >= 0; --i)
		{
			tasks.get(i).run();
		}

		boolean interrupted = false;
		for (int i = 0; i < tasks.size(); ++i)
		{
			while (true)
			{
				try
				{
					tasks.get(i).get();
					break;
				}
				catch (InterruptedException ex)
				{
					interrupted = true;
				}
				catch (ExecutionException ex)
				{
					log.error("error uploading models", ex);
					break;
				}
			}

			Batch batch = batches.get(i);
			batch.size = 0;
			batch.faces = 0;
		}
		tasks.clear();
		numBatches = 0;

		if (interrupted)
		{
			Thread.currentThread().interrupt();
		}
	}

	void shutdown()
	{
		finish();
		executor.shutdown();
	}
}
