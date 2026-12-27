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
package net.runelite.client.plugins;

import com.google.common.reflect.ClassPath;
import com.google.common.reflect.ClassPath.ClassInfo;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.Assert.assertEquals;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class CorePluginScannerTest
{
	private static final String PACKAGE = "net.runelite.client.plugins";
	private static final String PATH = "net/runelite/client/plugins/";

	private static final String[] ENTRIES = {
		PATH + "Plugin.class",
		PATH + "b/BPlugin.class",
		PATH + "a/APlugin.class",
		PATH + "a/APlugin$Inner.class",
		PATH + "a/Outer$InnerPlugin.class",
		PATH + "a/APluginPanel.class",
		PATH + "a/Plugin.txt",
		"net/runelite/client/pluginsother/OtherPlugin.class",
	};

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	/**
	 * Fails if a core plugin doesn't follow the naming convention the scanner depends on
	 */
	@Test
	public void testFindsEveryCorePlugin() throws IOException
	{
		ClassLoader classLoader = getClass().getClassLoader();
		TreeSet<String> expected = new TreeSet<>();
		for (ClassInfo classInfo : ClassPath.from(classLoader).getTopLevelClassesRecursive(PACKAGE))
		{
			Class<?> clazz = classInfo.load();
			if (clazz.getSuperclass() == Plugin.class || clazz.isAnnotationPresent(PluginDescriptor.class))
			{
				expected.add(clazz.getName());
			}
		}

		TreeSet<String> found = new TreeSet<>();
		for (String name : CorePluginScanner.findPluginClassNames(classLoader, PACKAGE))
		{
			try
			{
				Class<?> clazz = Class.forName(name, false, classLoader);
				if (clazz.getSuperclass() == Plugin.class || clazz.isAnnotationPresent(PluginDescriptor.class))
				{
					found.add(name);
				}
			}
			catch (ClassNotFoundException e)
			{
				throw new AssertionError(e);
			}
		}

		assertEquals(expected, found);
	}

	@Test
	public void testJarWithDirectoryEntries() throws IOException
	{
		assertScan(jar(true));
	}

	@Test
	public void testJarWithoutDirectoryEntries() throws IOException
	{
		assertScan(jar(false));
	}

	@Test
	public void testDirectoryWithSpecialCharacters() throws IOException
	{
		File root = folder.newFolder("class path+%20");
		for (String entry : ENTRIES)
		{
			Path file = root.toPath().resolve(entry);
			Files.createDirectories(file.getParent());
			Files.createFile(file);
		}
		assertScan(root);
	}

	@Test
	public void testMultipleRoots() throws IOException
	{
		File other = folder.newFolder("other");
		Path file = other.toPath().resolve(PATH + "c/CPlugin.class");
		Files.createDirectories(file.getParent());
		Files.createFile(file);

		assertScan(new File[]{jar(true), other}, PACKAGE + ".Plugin", PACKAGE + ".a.APlugin", PACKAGE + ".b.BPlugin", PACKAGE + ".c.CPlugin");
	}

	private File jar(boolean directories) throws IOException
	{
		File jar = folder.newFile("with space " + directories + ".jar");
		try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar.toPath())))
		{
			if (directories)
			{
				out.putNextEntry(new ZipEntry(PATH));
			}
			for (String entry : ENTRIES)
			{
				out.putNextEntry(new ZipEntry(entry));
			}
		}
		return jar;
	}

	private static void assertScan(File root) throws IOException
	{
		assertScan(new File[]{root}, PACKAGE + ".Plugin", PACKAGE + ".a.APlugin", PACKAGE + ".b.BPlugin");
	}

	private static void assertScan(File[] roots, String... expected) throws IOException
	{
		URL[] urls = new URL[roots.length];
		for (int i = 0; i < roots.length; i++)
		{
			urls[i] = roots[i].toURI().toURL();
		}

		try (URLClassLoader classLoader = new URLClassLoader(urls, null))
		{
			assertEquals(Arrays.asList(expected), new ArrayList<>(CorePluginScanner.findPluginClassNames(classLoader, PACKAGE)));
		}
	}
}
