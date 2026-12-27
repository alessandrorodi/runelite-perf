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
package net.runelite.client.plugins.gpu;

import java.nio.IntBuffer;
import net.runelite.api.Model;
import net.runelite.api.Projection;

/**
 * Opens the package-private uploader to the lab.
 */
public final class LabUploader
{
	private final ModelUploader uploader = new ModelUploader();
	private final GpuPlugin.RenderThread thread = new GpuPlugin.RenderThread();

	public void temp(Model model, int orientation, int x, int y, int z, int[] camera, IntBuffer out)
	{
		uploader.uploadTempModel(model, orientation, x, y, z, camera[0], camera[1], camera[2], out);
	}

	public void sorted(Projection projection, Model model, int orientation, int x, int y, int z, int[] camera,
		IntBuffer opaque, IntBuffer alpha, boolean prioritySort)
	{
		uploader.uploadSortedModel(thread, projection, model, orientation, x, y, z, camera[0], camera[1], camera[2],
			opaque, alpha, prioritySort);
	}
}
