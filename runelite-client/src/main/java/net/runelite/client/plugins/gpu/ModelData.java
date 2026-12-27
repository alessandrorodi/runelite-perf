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

import net.runelite.api.Model;

/**
 * The parts of a {@link Model} required to upload it without sorting. Either refers to the arrays of
 * the model, or holds a copy of them, as the client may reuse them for the next model.
 */
class ModelData
{
	int faceCount, vertexCount;
	float[] vertexX, vertexY, vertexZ;
	int[] indices1, indices2, indices3;
	int[] color1, color2, color3;
	byte[] transparencies, bias, textureFaces;
	short[] textures;
	int[] texIndices1, texIndices2, texIndices3;
	byte overrideAmount, overrideHue, overrideSaturation, overrideLuminance;

	void wrap(Model model)
	{
		faceCount = model.getFaceCount();
		vertexCount = model.getVerticesCount();
		vertexX = model.getVerticesX();
		vertexY = model.getVerticesY();
		vertexZ = model.getVerticesZ();
		indices1 = model.getFaceIndices1();
		indices2 = model.getFaceIndices2();
		indices3 = model.getFaceIndices3();
		color1 = model.getFaceColors1();
		color2 = model.getFaceColors2();
		color3 = model.getFaceColors3();
		transparencies = model.getFaceTransparencies();
		bias = model.getFaceBias();
		textureFaces = model.getTextureFaces();
		textures = model.getFaceTextures();
		texIndices1 = model.getTexIndices1();
		texIndices2 = model.getTexIndices2();
		texIndices3 = model.getTexIndices3();
		overrideAmount = model.getOverrideAmount();
		overrideHue = model.getOverrideHue();
		overrideSaturation = model.getOverrideSaturation();
		overrideLuminance = model.getOverrideLuminance();
	}

	/**
	 * Number of faces which are uploaded
	 */
	int visibleFaceCount()
	{
		int count = 0;
		for (int i = 0; i < faceCount; ++i)
		{
			if (color3[i] != -2)
			{
				++count;
			}
		}
		return count;
	}
}
