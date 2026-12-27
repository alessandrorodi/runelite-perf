/*
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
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
import java.util.Arrays;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Projection;

class ModelUploader
{
	final int[] distances;
	final char[] zsortHead, zsortTail, zsortNext;

	private final float[] modelProjectedX;
	private final float[] modelProjectedY;

	private final float[] modelLocalX;
	private final float[] modelLocalY;
	private final float[] modelLocalZ;

	private final int[] numOfPriority;
	private final int[] eq10;
	private final int[] eq11;
	private final int[] lt10;
	private final int[][] orderedFaces;

	private final int[] faceOrder;
	private int minFz, maxFz;

	// staging buffers, copied to the mapped buffers in bulk
	private final int[] vertexBuffer;
	private final int[] alphaVertexBuffer;

	private final float[] u, v;
	private final ModelData modelData = new ModelData();

	static final int MAX_VERTEX_COUNT = 6500;
	static final int MAX_FACE_COUNT = 8192; // was 6500
	static final int MAX_DIAMETER = 6000;
	private static final int MAX_FACES_PER_PRIORITY = 4000; // was 2500
	private static final int VERTEX_SIZE = VAO.VERT_SIZE >> 2;
	private static final int FACE_SIZE = VERTEX_SIZE * 3;

	{
		distances = new int[MAX_VERTEX_COUNT];
		zsortHead = new char[MAX_DIAMETER];
		zsortTail = new char[MAX_DIAMETER];
		zsortNext = new char[MAX_FACE_COUNT];

		modelProjectedX = new float[MAX_VERTEX_COUNT];
		modelProjectedY = new float[MAX_VERTEX_COUNT];

		modelLocalX = new float[MAX_VERTEX_COUNT];
		modelLocalY = new float[MAX_VERTEX_COUNT];
		modelLocalZ = new float[MAX_VERTEX_COUNT];

		numOfPriority = new int[12];
		eq10 = new int[MAX_FACES_PER_PRIORITY];
		eq11 = new int[MAX_FACES_PER_PRIORITY];
		lt10 = new int[12];
		orderedFaces = new int[12][MAX_FACES_PER_PRIORITY];

		faceOrder = new int[MAX_FACE_COUNT];

		vertexBuffer = new int[MAX_FACE_COUNT * FACE_SIZE];
		alphaVertexBuffer = new int[MAX_FACE_COUNT * FACE_SIZE];

		u = new float[3];
		v = new float[3];
	}

	int uploadSortedModel(GpuPlugin.RenderThread rt, Projection proj, Model model, int orientation, int x, int y, int z,
		int cameraX, int cameraY, int cameraZ, IntBuffer opaqueBuffer, IntBuffer alphaBuffer, boolean prioritySort)
	{
		final int vertexCount = model.getVerticesCount();
		final float[] verticesX = model.getVerticesX();
		final float[] verticesY = model.getVerticesY();
		final float[] verticesZ = model.getVerticesZ();

		final int faceCount = Math.min(model.getFaceCount(), MAX_FACE_COUNT);
		final byte[] faceRenderPriorities = model.getFaceRenderPriorities();

		float orientSine = 0;
		float orientCosine = 0;
		int modelCameraX = cameraX - x;
		int modelCameraY = cameraY - y;
		int modelCameraZ = cameraZ - z;
		if (orientation != 0)
		{
			orientSine = Perspective.SINEF[orientation];
			orientCosine = Perspective.COSINEF[orientation];

			int inverseOrientation = (2048 - orientation) & 2047;
			int inverseSine = Perspective.SINE[inverseOrientation];
			int inverseCosine = Perspective.COSINE[inverseOrientation];
			int cameraX0 = modelCameraX;
			modelCameraX = modelCameraZ * inverseSine + cameraX0 * inverseCosine >> 16;
			modelCameraZ = modelCameraZ * inverseCosine - cameraX0 * inverseSine >> 16;
		}

		float[] p = proj.project(x, y, z, rt.tmp);
		int zero = (int) p[2];

		for (int v = 0; v < vertexCount; ++v)
		{
			float vertexX = verticesX[v];
			float vertexY = verticesY[v];
			float vertexZ = verticesZ[v];

			if (orientation != 0)
			{
				float x0 = vertexX;
				vertexX = vertexZ * orientSine + x0 * orientCosine;
				vertexZ = vertexZ * orientCosine - x0 * orientSine;
			}

			// move to local position
			vertexX += x;
			vertexY += y;
			vertexZ += z;

			modelLocalX[v] = vertexX;
			modelLocalY[v] = vertexY;
			modelLocalZ[v] = vertexZ;

			p = proj.project(vertexX, vertexY, vertexZ, rt.tmp);
			distances[v] = (int) p[2] - zero;
			if (p[2] >= 50)
			{
				modelProjectedX[v] = p[0] / p[2];
				modelProjectedY[v] = p[1] / p[2];
			}
			else
			{
				modelProjectedX[v] = -5000;
			}
		}

		final int diameter = model.getDiameter();
		final int radius = model.getRadius();
		if (diameter >= MAX_DIAMETER)
		{
			return 0;
		}

		// Bucketing and emitting are separate methods, so that each hot loop is compiled on its own
		bucketFaces(model, faceCount, diameter, radius);

		final int visibleFaces = faceRenderPriorities == null || !prioritySort
			? orderFaces(minFz, maxFz)
			: orderFacesByPriority(faceRenderPriorities, minFz, maxFz);

		emitFaces(model, visibleFaces, modelCameraX, modelCameraY, modelCameraZ, opaqueBuffer, alphaBuffer);
		return visibleFaces * 3;
	}

	private void bucketFaces(Model model, int faceCount, int diameter, int radius)
	{
		final int[] indices1 = model.getFaceIndices1();
		final int[] indices2 = model.getFaceIndices2();
		final int[] indices3 = model.getFaceIndices3();
		final int[] faceColors3 = model.getFaceColors3();

		// Bucket the visible faces by distance. Faces are visited in reverse and pushed to the front of
		// their bucket, which leaves each bucket in ascending face order.
		Arrays.fill(zsortHead, 0, diameter, (char) -1);

		int minFz = diameter, maxFz = 0;
		for (int face = faceCount - 1; face >= 0; --face)
		{
			if (faceColors3[face] == -2)
			{
				continue;
			}

			final int v1 = indices1[face];
			final int v2 = indices2[face];
			final int v3 = indices3[face];

			final float
				aX = modelProjectedX[v1],
				aY = modelProjectedY[v1],
				bX = modelProjectedX[v2],
				bY = modelProjectedY[v2],
				cX = modelProjectedX[v3],
				cY = modelProjectedY[v3];

			if (aX == -5000 || bX == -5000 || cX == -5000 || (aX - bX) * (cY - bY) - (cX - bX) * (aY - bY) > 0)
			{
				int distance = radius + (distances[v1] + distances[v2] + distances[v3]) / 3;
				assert distance >= 0 && distance < diameter;

				zsortNext[face] = zsortHead[distance];
				zsortHead[distance] = (char) face;

				minFz = Math.min(minFz, distance);
				maxFz = Math.max(maxFz, distance);
			}
		}

		this.minFz = minFz;
		this.maxFz = maxFz;
	}

	private void emitFaces(Model model, int visibleFaces, int modelCameraX, int modelCameraY, int modelCameraZ,
		IntBuffer opaqueBuffer, IntBuffer alphaBuffer)
	{
		final int[] indices1 = model.getFaceIndices1();
		final int[] indices2 = model.getFaceIndices2();
		final int[] indices3 = model.getFaceIndices3();

		final int[] faceColors1 = model.getFaceColors1();
		final int[] faceColors2 = model.getFaceColors2();
		final int[] faceColors3 = model.getFaceColors3();

		final short[] faceTextures = model.getFaceTextures();

		final byte[] transparencies = model.getFaceTransparencies();
		final byte modelTransparency = model.getTransparency();
		final byte[] bias = model.getFaceBias();
		final byte[] textureFaces = model.getTextureFaces();
		modelData.wrap(model);

		final byte overrideAmount = model.getOverrideAmount();
		final byte overrideHue = model.getOverrideHue();
		final byte overrideSat = model.getOverrideSaturation();
		final byte overrideLum = model.getOverrideLuminance();

		final int[] faceOrder = this.faceOrder;
		// Emit the faces in draw order
		int opaqueLen = 0, alphaLen = 0;
		for (int i = 0; i < visibleFaces; ++i)
		{
			final int face = faceOrder[i];

			int color1 = faceColors1[face];
			int color2 = faceColors2[face];
			int color3 = faceColors3[face];

			if (color3 == -1)
			{
				color2 = color3 = color1;
			}

			// HSL override is not applied to textured faces
			if (overrideAmount > 0 && (faceTextures == null || faceTextures[face] == -1))
			{
				color1 = interpolateHSL(color1, overrideHue, overrideSat, overrideLum, overrideAmount);
				color2 = interpolateHSL(color2, overrideHue, overrideSat, overrideLum, overrideAmount);
				color3 = interpolateHSL(color3, overrideHue, overrideSat, overrideLum, overrideAmount);
			}

			int alphaBias = 0;
			alphaBias |= faceTransparency(modelTransparency, transparencies != null ? transparencies[face] & 0xff : 0) << 24;
			alphaBias |= bias != null ? (bias[face] & 0xff) << 16 : 0;
			int texture = faceTextures != null ? faceTextures[face] + 1 : 0;

			// One call for both buffers, because putFace is large once inlined
			final boolean alpha = ((alphaBias | color1) & 0xff000000) != 0;
			putFace(alpha ? alphaVertexBuffer : vertexBuffer, alpha ? alphaLen : opaqueLen, modelData, face,
				indices1[face], indices2[face], indices3[face],
				alphaBias | color1, alphaBias | color2, alphaBias | color3, texture,
				textureFaces != null && textureFaces[face] != -1, modelCameraX, modelCameraY, modelCameraZ);
			if (alpha)
			{
				alphaLen += FACE_SIZE;
			}
			else
			{
				opaqueLen += FACE_SIZE;
			}
		}

		opaqueBuffer.put(vertexBuffer, 0, opaqueLen);
		alphaBuffer.put(alphaVertexBuffer, 0, alphaLen);
	}

	/**
	 * Order the bucketed faces back to front
	 */
	private int orderFaces(int minFz, int maxFz)
	{
		int len = 0;
		for (int i = maxFz; i >= minFz; --i)
		{
			for (char face = zsortHead[i]; face != (char) -1; face = zsortNext[face])
			{
				faceOrder[len++] = face;
			}
		}
		return len;
	}

	/**
	 * Order the bucketed faces by priority, and then back to front. Priorities 10 and 11 are
	 * interleaved with the others based on distance.
	 */
	private int orderFacesByPriority(byte[] faceRenderPriorities, int minFz, int maxFz)
	{
		Arrays.fill(numOfPriority, 0);
		Arrays.fill(lt10, 0);

		for (int i = maxFz; i >= minFz; --i)
		{
			for (char face = zsortHead[i]; face != (char) -1; face = zsortNext[face])
			{
				final byte pri = faceRenderPriorities[face];
				final int distIdx = numOfPriority[pri]++;

				orderedFaces[pri][distIdx] = face;
				if (pri < 10)
				{
					lt10[pri] += i;
				}
				else if (pri == 10)
				{
					eq10[distIdx] = i;
				}
				else
				{
					eq11[distIdx] = i;
				}
			}
		}

		int avg12 = 0;
		if (numOfPriority[1] > 0 || numOfPriority[2] > 0)
		{
			avg12 = (lt10[1] + lt10[2]) / (numOfPriority[1] + numOfPriority[2]);
		}

		int avg34 = 0;
		if (numOfPriority[3] > 0 || numOfPriority[4] > 0)
		{
			avg34 = (lt10[3] + lt10[4]) / (numOfPriority[3] + numOfPriority[4]);
		}

		int avg68 = 0;
		if (numOfPriority[6] > 0 || numOfPriority[8] > 0)
		{
			avg68 = (lt10[8] + lt10[6]) / (numOfPriority[8] + numOfPriority[6]);
		}

		// The dynamic faces are all of priority 10 followed by all of priority 11
		final int num10 = numOfPriority[10];
		final int numDynFaces = num10 + numOfPriority[11];
		int dynFace = 0;
		int len = 0;

		for (int pri = 0; pri < 10; ++pri)
		{
			if (pri == 0 || pri == 3 || pri == 5)
			{
				final int avg = pri == 0 ? avg12 : pri == 3 ? avg34 : avg68;
				while (dynFace < numDynFaces && dynFaceDistance(dynFace, num10) > avg)
				{
					faceOrder[len++] = dynFace(dynFace++, num10);
				}
			}

			final int priNum = numOfPriority[pri];
			System.arraycopy(orderedFaces[pri], 0, faceOrder, len, priNum);
			len += priNum;
		}

		while (dynFace < numDynFaces)
		{
			faceOrder[len++] = dynFace(dynFace++, num10);
		}

		return len;
	}

	private int dynFace(int idx, int num10)
	{
		return idx < num10 ? orderedFaces[10][idx] : orderedFaces[11][idx - num10];
	}

	private int dynFaceDistance(int idx, int num10)
	{
		return idx < num10 ? eq10[idx] : eq11[idx - num10];
	}

	private void putFace(int[] buffer, int off, ModelData model, int face, int v1, int v2, int v3,
		int abhsl1, int abhsl2, int abhsl3, int texture, boolean textureFace,
		int modelCameraX, int modelCameraY, int modelCameraZ)
	{
		// without a texture face the uvs are always (0, 0), (1, 0), (0, 1), see computeFaceUvs()
		int su0 = 0, sv0 = 0;
		int su1 = 256, sv1 = 0;
		int su2 = 0, sv2 = 256;
		if (textureFace)
		{
			computeFaceUvs(model.vertexX, model.vertexY, model.vertexZ, model.indices1, model.indices2, model.indices3,
				model.textureFaces, model.texIndices1, model.texIndices2, model.texIndices3,
				face, modelCameraX, modelCameraY, modelCameraZ, true, u, v);

			su0 = (int) (u[0] * 256f);
			sv0 = (int) (v[0] * 256f);

			su1 = (int) (u[1] * 256f);
			sv1 = (int) (v[1] * 256f);

			su2 = (int) (u[2] * 256f);
			sv2 = (int) (v[2] * 256f);
		}

		putVertex(buffer, off, v1, abhsl1, texture, su0, sv0);
		putVertex(buffer, off + VERTEX_SIZE, v2, abhsl2, texture, su1, sv1);
		putVertex(buffer, off + VERTEX_SIZE * 2, v3, abhsl3, texture, su2, sv2);
	}

	private void putVertex(int[] buffer, int off, int vertex, int abhsl, int texture, int su, int sv)
	{
		buffer[off] = Float.floatToRawIntBits(modelLocalX[vertex]);
		buffer[off + 1] = Float.floatToRawIntBits(modelLocalY[vertex]);
		buffer[off + 2] = Float.floatToRawIntBits(modelLocalZ[vertex]);
		buffer[off + 3] = abhsl;
		buffer[off + 4] = (su & 0xffff) << 16 | (texture & 0xffff);
		buffer[off + 5] = sv & 0xffff;
	}

	private static int faceTransparency(byte modelTransparency, int faceTransparency)
	{
		if (modelTransparency == -1)
		{
			return 255;
		}
		int t = modelTransparency & 255;
		if (t > 0 && faceTransparency < 253)
		{
			int a = (253 - faceTransparency) * t >> 8;
			assert (faceTransparency & 255) == faceTransparency;
			return faceTransparency + a;
		}
		return faceTransparency;
	}

	// temp draw
	int uploadTempModel(Model model, int orientation, int x, int y, int z,
		int cameraX, int cameraY, int cameraZ, IntBuffer buffer)
	{
		modelData.wrap(model);
		return uploadTempModel(modelData, orientation, x, y, z, cameraX, cameraY, cameraZ, buffer);
	}

	int uploadTempModel(ModelData model, int orientation, int x, int y, int z,
		int cameraX, int cameraY, int cameraZ, IntBuffer buffer)
	{
		final int triangleCount = model.faceCount;
		final int vertexCount = model.vertexCount;

		final float[] verticesX = model.vertexX;
		final float[] verticesY = model.vertexY;
		final float[] verticesZ = model.vertexZ;

		final int[] indices1 = model.indices1;
		final int[] indices2 = model.indices2;
		final int[] indices3 = model.indices3;

		final int[] color1s = model.color1;
		final int[] color2s = model.color2;
		final int[] color3s = model.color3;

		final byte[] transparencies = model.transparencies;

		final short[] faceTextures = model.textures;

		final byte[] bias = model.bias;
		final byte[] textureFaces = model.textureFaces;

		final byte overrideAmount = model.overrideAmount;
		final byte overrideHue = model.overrideHue;
		final byte overrideSat = model.overrideSaturation;
		final byte overrideLum = model.overrideLuminance;

		float orientSine = 0;
		float orientCosine = 0;
		int modelCameraX = cameraX - x;
		int modelCameraY = cameraY - y;
		int modelCameraZ = cameraZ - z;
		if (orientation != 0)
		{
			orientSine = Perspective.SINEF[orientation];
			orientCosine = Perspective.COSINEF[orientation];

			int inverseOrientation = (2048 - orientation) & 2047;
			int inverseSine = Perspective.SINE[inverseOrientation];
			int inverseCosine = Perspective.COSINE[inverseOrientation];
			int cameraX0 = modelCameraX;
			modelCameraX = modelCameraZ * inverseSine + cameraX0 * inverseCosine >> 16;
			modelCameraZ = modelCameraZ * inverseCosine - cameraX0 * inverseSine >> 16;
		}

		for (int v = 0; v < vertexCount; ++v)
		{
			float vertexX = verticesX[v];
			float vertexY = verticesY[v];
			float vertexZ = verticesZ[v];

			if (orientation != 0)
			{
				float x0 = vertexX;
				vertexX = vertexZ * orientSine + x0 * orientCosine;
				vertexZ = vertexZ * orientCosine - x0 * orientSine;
			}

			vertexX += x;
			vertexY += y;
			vertexZ += z;

			modelLocalX[v] = vertexX;
			modelLocalY[v] = vertexY;
			modelLocalZ[v] = vertexZ;
		}

		int len = 0;
		int off = 0;
		for (int face = 0; face < triangleCount; ++face)
		{
			int color1 = color1s[face];
			int color2 = color2s[face];
			int color3 = color3s[face];

			if (color3 == -1)
			{
				color2 = color3 = color1;
			}
			else if (color3 == -2)
			{
				continue;
			}

			// HSL override is not applied to textured faces
			if (overrideAmount > 0 && (faceTextures == null || faceTextures[face] == -1))
			{
				color1 = interpolateHSL(color1, overrideHue, overrideSat, overrideLum, overrideAmount);
				color2 = interpolateHSL(color2, overrideHue, overrideSat, overrideLum, overrideAmount);
				color3 = interpolateHSL(color3, overrideHue, overrideSat, overrideLum, overrideAmount);
			}

			int alphaBias = 0;
			alphaBias |= transparencies != null ? (transparencies[face] & 0xff) << 24 : 0;
			alphaBias |= bias != null ? (bias[face] & 0xff) << 16 : 0;
			int texture = faceTextures != null ? faceTextures[face] + 1 : 0;

			if (off == vertexBuffer.length)
			{
				buffer.put(vertexBuffer, 0, off);
				off = 0;
			}

			putFace(vertexBuffer, off, model, face, indices1[face], indices2[face], indices3[face],
				alphaBias | color1, alphaBias | color2, alphaBias | color3, texture,
				textureFaces != null && textureFaces[face] != -1, modelCameraX, modelCameraY, modelCameraZ);
			off += FACE_SIZE;
			len += 3;
		}

		buffer.put(vertexBuffer, 0, off);
		return len;
	}

	private static int interpolateHSL(int hsl, byte hue2, byte sat2, byte lum2, byte lerp)
	{
		int hue = hsl >> 10 & 63;
		int sat = hsl >> 7 & 7;
		int lum = hsl & 127;
		int var9 = lerp & 255;
		if (hue2 != -1)
		{
			hue += var9 * (hue2 - hue) >> 7;
		}

		if (sat2 != -1)
		{
			sat += var9 * (sat2 - sat) >> 7;
		}

		if (lum2 != -1)
		{
			lum += var9 * (lum2 - lum) >> 7;
		}

		return (hue << 10 | sat << 7 | lum) & 65535;
	}

	static void computeFaceUvs(Model model, int face,
		float cameraX, float cameraY, float cameraZ, boolean project, float[] u, float[] v)
	{
		final float[] vertexX = model.getVerticesX();
		final float[] vertexY = model.getVerticesY();
		final float[] vertexZ = model.getVerticesZ();

		final int[] indices1 = model.getFaceIndices1();
		final int[] indices2 = model.getFaceIndices2();
		final int[] indices3 = model.getFaceIndices3();

		final byte[] textureFaces = model.getTextureFaces();
		final int[] texIndices1 = model.getTexIndices1();
		final int[] texIndices2 = model.getTexIndices2();
		final int[] texIndices3 = model.getTexIndices3();

		computeFaceUvs(vertexX, vertexY, vertexZ, indices1, indices2, indices3,
			textureFaces, texIndices1, texIndices2, texIndices3,
			face, cameraX, cameraY, cameraZ, project, u, v);
	}

	private static void computeFaceUvs(float[] vertexX, float[] vertexY, float[] vertexZ,
		int[] indices1, int[] indices2, int[] indices3,
		byte[] textureFaces, int[] texIndices1, int[] texIndices2, int[] texIndices3,
		int face, float cameraX, float cameraY, float cameraZ, boolean project, float[] u, float[] v)
	{
		if (textureFaces != null && textureFaces[face] != -1)
		{
			final int triangleA = indices1[face];
			final int triangleB = indices2[face];
			final int triangleC = indices3[face];

			int tfaceIdx = textureFaces[face] & 0xff;
			int texA = texIndices1[tfaceIdx];
			int texB = texIndices2[tfaceIdx];
			int texC = texIndices3[tfaceIdx];

			// t1 = vertex[texA]
			float t1x = vertexX[texA];
			float t1y = vertexY[texA];
			float t1z = vertexZ[texA];
			// tangent = vertex[texB] - t1
			float tangentX = vertexX[texB] - t1x;
			float tangentY = vertexY[texB] - t1y;
			float tangentZ = vertexZ[texB] - t1z;
			// bitangent = vertex[texC] - t1
			float bitangentX = vertexX[texC] - t1x;
			float bitangentY = vertexY[texC] - t1y;
			float bitangentZ = vertexZ[texC] - t1z;

			// normal = tangent x bitangent
			float normalX = tangentY * bitangentZ - tangentZ * bitangentY;
			float normalY = tangentZ * bitangentX - tangentX * bitangentZ;
			float normalZ = tangentX * bitangentY - tangentY * bitangentX;

			float faceAx = vertexX[triangleA];
			float faceAy = vertexY[triangleA];
			float faceAz = vertexZ[triangleA];
			float faceBx = vertexX[triangleB];
			float faceBy = vertexY[triangleB];
			float faceBz = vertexZ[triangleB];
			float faceCx = vertexX[triangleC];
			float faceCy = vertexY[triangleC];
			float faceCz = vertexZ[triangleC];

			if (project)
			{
				// ray = camera - faceA
				float rayX = cameraX - faceAx;
				float rayY = cameraY - faceAy;
				float rayZ = cameraZ - faceAz;
				// faceA += ray * ((t1 - faceA) ⋅ normal) / (ray ⋅ normal)
				float scale = ((t1x - faceAx) * normalX + (t1y - faceAy) * normalY + (t1z - faceAz) * normalZ) /
					(rayX * normalX + rayY * normalY + rayZ * normalZ);
				faceAx += rayX * scale;
				faceAy += rayY * scale;
				faceAz += rayZ * scale;

				// ray = camera - faceB
				rayX = cameraX - faceBx;
				rayY = cameraY - faceBy;
				rayZ = cameraZ - faceBz;
				// faceB += ray * ((t2 - faceB) ⋅ normal) / (ray ⋅ normal)
				scale = ((vertexX[texB] - faceBx) * normalX + (vertexY[texB] - faceBy) * normalY +
					(vertexZ[texB] - faceBz) * normalZ) /
					(rayX * normalX + rayY * normalY + rayZ * normalZ);
				faceBx += rayX * scale;
				faceBy += rayY * scale;
				faceBz += rayZ * scale;

				// ray = camera - faceC
				rayX = cameraX - faceCx;
				rayY = cameraY - faceCy;
				rayZ = cameraZ - faceCz;
				// faceC += ray * ((t3 - faceC) ⋅ normal) / (ray ⋅ normal)
				scale = ((vertexX[texC] - faceCx) * normalX + (vertexY[texC] - faceCy) * normalY +
					(vertexZ[texC] - faceCz) * normalZ) /
					(rayX * normalX + rayY * normalY + rayZ * normalZ);
				faceCx += rayX * scale;
				faceCy += rayY * scale;
				faceCz += rayZ * scale;
			}

			float relativeAx = faceAx - t1x;
			float relativeAy = faceAy - t1y;
			float relativeAz = faceAz - t1z;
			float relativeBx = faceBx - t1x;
			float relativeBy = faceBy - t1y;
			float relativeBz = faceBz - t1z;
			float relativeCx = faceCx - t1x;
			float relativeCy = faceCy - t1y;
			float relativeCz = faceCz - t1z;

			// uAxis = bitangent x normal
			float uAxisX = bitangentY * normalZ - bitangentZ * normalY;
			float uAxisY = bitangentZ * normalX - bitangentX * normalZ;
			float uAxisZ = bitangentX * normalY - bitangentY * normalX;

			float inverseUDenominator = 1.0F / (uAxisX * tangentX + uAxisY * tangentY + uAxisZ * tangentZ);

			u[0] = (uAxisX * relativeAx + uAxisY * relativeAy + uAxisZ * relativeAz) * inverseUDenominator;
			u[1] = (uAxisX * relativeBx + uAxisY * relativeBy + uAxisZ * relativeBz) * inverseUDenominator;
			u[2] = (uAxisX * relativeCx + uAxisY * relativeCy + uAxisZ * relativeCz) * inverseUDenominator;

			// vAxis = tangent x normal
			float vAxisX = tangentY * normalZ - tangentZ * normalY;
			float vAxisY = tangentZ * normalX - tangentX * normalZ;
			float vAxisZ = tangentX * normalY - tangentY * normalX;

			float inverseVDenominator = 1.0F / (vAxisX * bitangentX + vAxisY * bitangentY + vAxisZ * bitangentZ);

			v[0] = (vAxisX * relativeAx + vAxisY * relativeAy + vAxisZ * relativeAz) * inverseVDenominator;
			v[1] = (vAxisX * relativeBx + vAxisY * relativeBy + vAxisZ * relativeBz) * inverseVDenominator;
			v[2] = (vAxisX * relativeCx + vAxisY * relativeCy + vAxisZ * relativeCz) * inverseVDenominator;
		}
		else
		{
			// Without a texture face, the client assigns tex = triangle, but the resulting
			// calculations can be reduced:
			//
			// t1 = vertex[texA]
			// tangent = vertex[texB] - t1
			// bitangent = vertex[texC] - t1
			//
			// relativeA = 0
			// relativeB = tangent
			// relativeC = bitangent
			//
			// normal = tangent x bitangent
			//
			// uAxis = bitangent x normal
			// u0 = (uAxis . relativeA) / (uAxis . tangent) // 0 because relativeA is 0
			// u1 = (uAxis . relativeB) / (uAxis . tangent) // 1 because relativeB=tangent
			// u2 = (uAxis . relativeC) / (uAxis . tangent) // 0 because uAxis is perpendicular to bitangent/relativeC
			//
			// vAxis = tangent x normal
			// v0 = (vAxis . relativeA) / (vAxis ⋅ bitangent) // 0 because relativeA is 0
			// v1 = (vAxis . relativeB) / (vAxis ⋅ bitangent) // 0 because vAxis is perpendicular to tangent/relativeB
			// v2 = (vAxis . relativeC) / (vAxis ⋅ bitangent) // 1 because relativeC=bitangent

			u[0] = 0f;
			v[0] = 0f;

			u[1] = 1f;
			v[1] = 0f;

			u[2] = 0f;
			v[2] = 1f;
		}
	}
}
