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

import java.nio.FloatBuffer;
import net.runelite.client.plugins.gpu.template.Template;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL33C.*;

/**
 * Upstream's scene shaders, compiled either as they are or with a candidate change applied to their
 * source. The changes are text replacements that fail if upstream's line is gone, so a candidate never
 * drifts from the shader it is compared with.
 */
class SceneProgram
{
	private static final int COLOR_UNIT = 2;
	private static int colors;

	final int id;
	private final int uniBase, uniEntityProj, uniEntityTint;

	/**
	 * @param indirect take the zone offset from a vertex attribute, for {@link IndirectZones}
	 * @param flat     leave out the HSL to RGB conversion per fragment. Upstream always computes it, but
	 *                 multiplies it by zero when smooth banding is on, which is the default.
	 * @param table    look vertex colours up in a table instead of converting HSL to RGB per vertex
	 */
	SceneProgram(boolean indirect, boolean flat, boolean table)
	{
		id = new Shader()
			.add(GL_VERTEX_SHADER, "vert.glsl")
			.add(GL_FRAGMENT_SHADER, "frag.glsl")
			.compile(template(indirect, flat, table));
		uniBase = glGetUniformLocation(id, "base");
		uniEntityProj = glGetUniformLocation(id, "entityProj");
		uniEntityTint = glGetUniformLocation(id, "entityTint");
	}

	static Template template(boolean indirect, boolean flat, boolean table)
	{
		return new Template()
			.add(key ->
			{
				switch (key)
				{
					case "texture_config":
						return "#define TEXTURE_COUNT 256\n";
					case "colorblind_mode":
						return "#define COLORBLIND_MODE 0\n";
					case "sampling_mode":
						return "#define SAMPLING_MODE 5\n"; // hybrid, the default
				}
				return null;
			})
			.add(key ->
			{
				// Template expands the includes of what this returns
				String source = Resources.text(key);
				if (key.equals("vert.glsl"))
				{
					if (indirect)
					{
						source = replace(source, "uniform ivec3 base;",
							"layout(location = " + IndirectZones.BASE_LOCATION + ") in ivec3 base;");
					}
					if (table)
					{
						source = replace(source, "uniform ivec4 entityTint;", "uniform ivec4 entityTint;\nlayout(binding = " + COLOR_UNIT + ") uniform sampler2D colors;");
						// Shader validates before any uniform is set, so the unit has to be in the source
						source = replace(source, "#version 330", "#version 330\n#extension GL_ARB_shading_language_420pack : require");
						source = replace(source, "vec3 rgb = hslToRgb(hsl);",
							"vec3 rgb = entityTint.w == 0 ? texelFetch(colors, ivec2(abhsl & 255, abhsl >> 8 & 255), 0).rgb : hslToRgb(hsl);");
					}
				}
				if (key.equals("frag.glsl") && flat)
				{
					source = replace(source, "mix(fColor.rgb, hslToRgb(hsl), smoothBanding)", "fColor.rgb");
				}
				return source;
			});
	}

	private static String replace(String source, String from, String to)
	{
		if (!source.contains(from))
		{
			throw new IllegalStateException("upstream's shader no longer contains: " + from);
		}
		return source.replace(from, to);
	}

	void use(View view, float brightness)
	{
		glUseProgram(id);
		GpuPlugin.uniBase = uniBase;
		GpuPlugin.uniEntityProj = uniEntityProj;
		GpuPlugin.uniEntityTint = uniEntityTint;

		// the uniforms that GpuPlugin.preSceneDrawToplevel sets, with the default settings
		glUniform1i(loc("useFog"), 0);
		glUniform4f(loc("fogColor"), 0.45f, 0.55f, 0.7f, 1f);
		glUniform1i(loc("fogDepth"), 0);
		glUniform1i(loc("drawDistance"), view.drawDistance * 128);
		glUniform1i(loc("expandedMapLoadingChunks"), 5);
		glUniform1f(loc("brightness"), brightness);
		glUniform1f(loc("smoothBanding"), 0f);
		glUniform1f(loc("textureLightMode"), 0f);
		glUniform1i(loc("tick"), 17);
		glUniformMatrix4fv(loc("worldProj"), false, view.projection);
		glUniformMatrix4fv(uniEntityProj, false, Mat4.identity());
		glUniform4i(uniEntityTint, 0, 0, 0, 0);
		glUniformBlockBinding(id, glGetUniformBlockIndex(id, "uniforms"), 0);
		glUniform1i(loc("textures"), 1);
	}

	private int loc(String name)
	{
		return glGetUniformLocation(id, name);
	}

	/** Fills the colour table with upstream's own hslToRgb, run on the GPU, so the values match. */
	static void createColorTable(float brightness)
	{
		int vs = shader(GL_VERTEX_SHADER, "#version 330\nvoid main() {\n"
			+ "  gl_Position = vec4(gl_VertexID == 1 ? 3 : -1, gl_VertexID == 2 ? 3 : -1, 0, 1);\n}\n");
		int fs = shader(GL_FRAGMENT_SHADER, "#version 330\nuniform float brightness;\nout vec4 color;\n"
			+ Resources.text("hsl_to_rgb.glsl")
			+ "\nvoid main() {\n  int hsl = int(gl_FragCoord.y) << 8 | int(gl_FragCoord.x);\n"
			+ "  color = vec4(hslToRgb(vec3(hsl >> 10 & 63, hsl >> 7 & 7, hsl & 127)), 1.f);\n}\n");
		int program = glCreateProgram();
		glAttachShader(program, vs);
		glAttachShader(program, fs);
		glLinkProgram(program);
		if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE)
		{
			throw new ShaderException(glGetProgramInfoLog(program));
		}

		colors = glGenTextures();
		glActiveTexture(GL_TEXTURE0 + COLOR_UNIT);
		glBindTexture(GL_TEXTURE_2D, colors);
		glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA32F, 256, 256, 0, GL_RGBA, GL_FLOAT, (FloatBuffer) null);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
		glActiveTexture(GL_TEXTURE0);

		int fbo = glGenFramebuffers();
		int vao = glGenVertexArrays();
		glBindFramebuffer(GL_FRAMEBUFFER, fbo);
		glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colors, 0);
		glViewport(0, 0, 256, 256);
		glUseProgram(program);
		glUniform1f(glGetUniformLocation(program, "brightness"), brightness);
		glBindVertexArray(vao);
		glDrawArrays(GL_TRIANGLES, 0, 3);
		glBindVertexArray(0);
		glBindFramebuffer(GL_FRAMEBUFFER, 0);
		glDeleteFramebuffers(fbo);
		glDeleteVertexArrays(vao);
		glDeleteProgram(program);
		glDeleteShader(vs);
		glDeleteShader(fs);
	}

	private static int shader(int type, String source)
	{
		int shader = glCreateShader(type);
		glShaderSource(shader, source);
		glCompileShader(shader);
		if (glGetShaderi(shader, GL_COMPILE_STATUS) != GL_TRUE)
		{
			throw new ShaderException(glGetShaderInfoLog(shader));
		}
		return shader;
	}

	/** Texture array in the format TextureManager uses, on unit 1. Some textures have holes. */
	static void createTextures()
	{
		int n = 128;
		int id = glGenTextures();
		glActiveTexture(GL_TEXTURE1);
		glBindTexture(GL_TEXTURE_2D_ARRAY, id);
		glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, n, n, SyntheticScene.TEXTURES, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0L);
		java.nio.ByteBuffer px = BufferUtils.createByteBuffer(n * n * 4);
		for (int t = 0; t < SyntheticScene.TEXTURES; ++t)
		{
			px.clear();
			for (int y = 0; y < n; ++y)
			{
				for (int x = 0; x < n; ++x)
				{
					int v = 90 + ((x * (t + 3) ^ y * (t % 5 + 1)) & 127);
					boolean hole = t % 4 == 0 && (x / 16 + y / 16) % 3 == 0;
					px.put((byte) (v * (t * 37 % 100 + 100) / 200)).put((byte) (v * (t * 61 % 100 + 100) / 200))
						.put((byte) (v * (t * 17 % 100 + 100) / 200)).put((byte) (hole ? 0 : 255));
				}
			}
			px.flip();
			glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, t, n, n, 1, GL_RGBA, GL_UNSIGNED_BYTE, px);
		}
		glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_NEAREST_MIPMAP_LINEAR);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_T, GL_REPEAT);
		glActiveTexture(GL_TEXTURE0);
	}
}
