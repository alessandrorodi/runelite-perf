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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Finds the names of the core plugin classes.
 * <p>
 * Only the classpath roots which contain the plugin package are listed, and only classes following the
 * {@code *Plugin} naming convention are returned, so neither unrelated jars nor plugin support classes have
 * to be read to find the plugins.
 */
class CorePluginScanner
{
	private static final String PLUGIN_SUFFIX = "Plugin.class";

	private CorePluginScanner()
	{
	}

	/**
	 * @return sorted names of the top level classes named {@code *Plugin} in the package or its subpackages
	 */
	static Collection<String> findPluginClassNames(ClassLoader classLoader, String packageName) throws IOException
	{
		String packagePath = packageName.replace('.', '/') + "/";
		Set<String> names = new TreeSet<>();
		for (URL root : findRoots(classLoader, packagePath))
		{
			switch (root.getProtocol())
			{
				case "file":
					scanDirectory(root, packagePath, names);
					break;
				case "jar":
					scanJar(root, packagePath, names);
					break;
				default:
					throw new IOException("unsupported classpath entry " + root);
			}
		}
		return names;
	}

	private static Set<URL> findRoots(ClassLoader classLoader, String packagePath) throws IOException
	{
		Set<URL> roots = new LinkedHashSet<>(Collections.list(classLoader.getResources(packagePath)));
		// jars are not required to have directory entries, so also locate the root by a class which has to exist
		String anchor = Plugin.class.getName().replace('.', '/') + ".class";
		URL url = classLoader.getResource(anchor);
		if (url != null)
		{
			roots.add(new URL(url, "."));
		}
		if (roots.isEmpty())
		{
			throw new IOException("unable to locate " + anchor);
		}
		return roots;
	}

	private static void scanDirectory(URL url, String packagePath, Set<String> names) throws IOException
	{
		Path directory = toPath(url);
		try (Stream<Path> files = Files.walk(directory))
		{
			files.forEach(file -> addClass(packagePath + directory.relativize(file).toString().replace('\\', '/'), packagePath, names));
		}
		catch (UncheckedIOException e)
		{
			throw new IOException(e);
		}
	}

	private static void scanJar(URL url, String packagePath, Set<String> names) throws IOException
	{
		URL jarUrl = ((JarURLConnection) url.openConnection()).getJarFileURL();
		try (JarFile jar = new JarFile(toPath(jarUrl).toFile()))
		{
			jar.stream().forEach(entry -> addClass(entry.getName(), packagePath, names));
		}
	}

	private static Path toPath(URL url) throws IOException
	{
		try
		{
			return Paths.get(url.toURI());
		}
		catch (URISyntaxException e)
		{
			throw new IOException(e);
		}
	}

	private static void addClass(String path, String packagePath, Set<String> names)
	{
		if (path.startsWith(packagePath) && path.endsWith(PLUGIN_SUFFIX) && path.indexOf('$') == -1)
		{
			names.add(path.substring(0, path.length() - ".class".length()).replace('/', '.'));
		}
	}
}
