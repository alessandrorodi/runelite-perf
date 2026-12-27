/*
 * Copyright (c) 2026, RuneLite Perf contributors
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
package net.runelite.client.externalplugins;

import com.google.common.io.ByteStreams;
import com.google.common.io.Files;
import com.google.gson.Gson;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.CRC32;
import java.util.zip.ZipException;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class PluginHubClassLoaderTest
{
	private static final String[] NAMES = {
		"runelite_plugin.json", "hub/", "hub", "hub/a.txt", "hub/b c#d%20+?.txt", "hub/stored.bin", "hub/large.bin",
		"hub/empty", "hub/versioned.txt", "hub/future.txt", "META-INF/MANIFEST.MF", "missing", "hub/missing", "/hub/a.txt", ""
	};

	public static class Loaded
	{
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private File file;
	private byte[] bytes;
	private PluginHubManifest.JarData jarData;

	@Before
	public void before() throws IOException
	{
		byte[] large = new byte[300_000];
		new Random(1).nextBytes(large);
		String loaded = Loaded.class.getName().replace('.', '/') + ".class";

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (JarOutputStream jar = new JarOutputStream(out))
		{
			add(jar, "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\nMulti-Release: true\r\nImplementation-Version: 7\r\n\r\n");
			add(jar, "runelite_plugin.json", "{\"internalName\":\"a\",\"plugins\":[]}");
			jar.putNextEntry(new JarEntry("hub/"));
			add(jar, "hub/a.txt", "a");
			add(jar, "hub/b c#d%20+?.txt", "b");
			add(jar, "hub/empty", "");
			add(jar, "hub/large.bin", large);
			add(jar, "hub/versioned.txt", "base");
			add(jar, "META-INF/versions/9/hub/versioned.txt", "9");
			add(jar, "META-INF/versions/11/hub/versioned.txt", "11");
			add(jar, "META-INF/versions/9999/hub/future.txt", "future");
			add(jar, loaded, ByteStreams.toByteArray(getClass().getResourceAsStream("/" + loaded)));

			JarEntry stored = new JarEntry("hub/stored.bin");
			CRC32 crc = new CRC32();
			crc.update(large);
			stored.setMethod(JarEntry.STORED);
			stored.setSize(large.length);
			stored.setCrc(crc.getValue());
			jar.putNextEntry(stored);
			jar.write(large);
			jar.setComment("comment");
		}

		bytes = out.toByteArray();
		file = temporaryFolder.newFile("plugin with space.jar");
		Files.write(bytes, file);
		jarData = new PluginHubManifest.JarData()
		{
			@Override
			File getJarFile()
			{
				return file;
			}
		};
	}

	private static void add(JarOutputStream jar, String name, String contents) throws IOException
	{
		add(jar, name, contents.getBytes(StandardCharsets.UTF_8));
	}

	private static void add(JarOutputStream jar, String name, byte[] contents) throws IOException
	{
		jar.putNextEntry(new JarEntry(name));
		jar.write(contents);
	}

	@Test
	public void testResourcesMatchUrlClassLoader() throws IOException
	{
		try (URLClassLoader expected = new URLClassLoader(new URL[]{file.toURI().toURL()}, null);
			PluginHubClassLoader actual = new PluginHubClassLoader(jarData, bytes, new Gson()))
		{
			for (String name : NAMES)
			{
				URL expectedUrl = expected.findResource(name);
				URL actualUrl = actual.findResource(name);
				if (expectedUrl == null || name.isEmpty())
				{
					assertNull(name, actualUrl);
					assertTrue(name, Collections.list(actual.findResources(name)).isEmpty());
					continue;
				}

				assertNotNull(name, actualUrl);
				if (!name.equals("hub"))
				{
					// a directory without the slash only gets one in the url of a multi-release jar, which doesn't matter
					assertEquals(expectedUrl.toString().toLowerCase(), actualUrl.toString().toLowerCase());
				}
				assertEquals(1, Collections.list(actual.findResources(name)).size());
				assertArrayEquals(name, ByteStreams.toByteArray(expectedUrl.openStream()), ByteStreams.toByteArray(actualUrl.openStream()));
			}
		}
	}

	@Test
	public void testNothingIsReadFromTheFile() throws Exception
	{
		assertTrue(file.delete());

		try (PluginHubClassLoader cl = new PluginHubClassLoader(jarData, bytes, new Gson()))
		{
			assertEquals("a", cl.getStub().getInternalName());
			assertSame(cl, cl.findClass(Loaded.class.getName()).getClassLoader());

			URL url = cl.getResource("hub/a.txt");
			assertEquals("a", read(url));
			assertEquals("b", read(new URL(url, "b%20c%23d%2520+%3F.txt")));
			assertFails(IOException.class, () -> read(new URL(url, "missing")));
			assertFails(ClassNotFoundException.class, () -> cl.loadClass("hub.Missing"));
		}
	}

	@Test
	public void testClassMetadata() throws Exception
	{
		try (PluginHubClassLoader cl = new PluginHubClassLoader(jarData, bytes, new Gson()))
		{
			Class<?> clazz = cl.findClass(Loaded.class.getName());
			assertNotSame(Loaded.class, clazz);
			assertEquals("7", clazz.getPackage().getImplementationVersion());
			assertEquals(file.toURI().toURL(), clazz.getProtectionDomain().getCodeSource().getLocation());
		}
	}

	@Test
	public void testCorruptJars()
	{
		assertFails(ZipException.class, () -> new PluginHubClassLoader(jarData, new byte[0], new Gson()));
		assertFails(ZipException.class, () -> new PluginHubClassLoader(jarData, new byte[100], new Gson()));

		// anything may happen to the contents, but only with the usual exceptions
		Random random = new Random(2);
		for (int i = 0; i < 2000; i++)
		{
			byte[] corrupt = bytes.clone();
			for (int j = 0; j < 5; j++)
			{
				corrupt[corrupt.length - 1 - random.nextInt(1500)] = (byte) random.nextInt();
			}
			try
			{
				PluginHubJar jar = new PluginHubJar(corrupt, file.toURI().toURL());
				for (String name : NAMES)
				{
					jar.read(name);
				}
			}
			catch (IOException expected)
			{
			}
		}
	}

	private static void assertFails(Class<? extends Exception> type, Callable<?> callable)
	{
		try
		{
			callable.call();
		}
		catch (Exception e)
		{
			assertTrue(e.toString(), type.isInstance(e));
			return;
		}
		throw new AssertionError("expected " + type);
	}

	private static String read(URL url) throws IOException
	{
		try (InputStream in = url.openStream())
		{
			return new String(ByteStreams.toByteArray(in), StandardCharsets.UTF_8);
		}
	}
}
