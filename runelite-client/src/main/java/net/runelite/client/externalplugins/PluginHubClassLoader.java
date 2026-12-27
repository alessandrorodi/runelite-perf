/*
 * Copyright (c) 2019 Abex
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

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.invoke.MethodHandles;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.security.CodeSource;
import java.security.cert.Certificate;
import java.util.Collections;
import java.util.Enumeration;
import java.util.jar.Manifest;
import lombok.Getter;
import lombok.Setter;
import net.runelite.client.util.ReflectUtil;

/**
 * Loads a plugin from the bytes of its jar, so that everything it loads was covered by the check of those bytes,
 * whatever happens to the file later.
 */
class PluginHubClassLoader extends URLClassLoader implements ReflectUtil.PrivateLookupableClassLoader
{
	@Getter
	private final PluginHubManifest.JarData jarData;

	@Getter
	private final PluginHubManifest.Stub stub;

	@Getter
	@Setter
	private MethodHandles.Lookup lookup;

	private final URL url;
	private final PluginHubJar jar;

	/**
	 * @param bytes the contents of the jar, which must have been checked
	 */
	PluginHubClassLoader(PluginHubManifest.JarData jarData, byte[] bytes, Gson gson) throws IOException
	{
		this(jarData, bytes, jarData.getJarFile().toURI().toURL(), gson);
	}

	private PluginHubClassLoader(PluginHubManifest.JarData jarData, byte[] bytes, URL url, Gson gson) throws IOException
	{
		// the url is only there for getURLs, since every lookup which would use it is overridden
		super(new URL[]{url}, PluginHubClassLoader.class.getClassLoader());
		this.jarData = jarData;
		this.url = url;
		this.jar = new PluginHubJar(bytes, url);
		try (InputStream is = getResourceAsStream("runelite_plugin.json"))
		{
			this.stub = gson.fromJson(new InputStreamReader(is, StandardCharsets.UTF_8), PluginHubManifest.Stub.class);
		}
		ReflectUtil.installLookupHelper(this);
	}

	@Override
	protected Class<?> findClass(String name) throws ClassNotFoundException
	{
		byte[] bytes;
		try
		{
			bytes = jar.read(name.replace('.', '/') + ".class");
		}
		catch (IOException e)
		{
			throw new ClassNotFoundException(name, e);
		}
		if (bytes == null)
		{
			throw new ClassNotFoundException(name);
		}

		int packageEnd = name.lastIndexOf('.');
		if (packageEnd != -1)
		{
			String packageName = name.substring(0, packageEnd);
			if (getDefinedPackage(packageName) == null)
			{
				definePackage(packageName, jar.getManifest() == null ? new Manifest() : jar.getManifest(), url);
			}
		}
		return defineClass(name, bytes, 0, bytes.length, new CodeSource(url, (Certificate[]) null));
	}

	@Override
	public URL findResource(String name)
	{
		return jar.getUrl(name);
	}

	@Override
	public Enumeration<URL> findResources(String name)
	{
		URL resource = findResource(name);
		return resource == null ? Collections.emptyEnumeration() : Collections.enumeration(Collections.singleton(resource));
	}

	@Override
	public Class<?> defineClass0(String name, byte[] b, int off, int len) throws ClassFormatError
	{
		return super.defineClass(name, b, off, len);
	}
}
