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

import com.google.common.collect.ImmutableSet;
import com.google.common.io.ByteStreams;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PluginClassPreloaderTest
{
	private static final Set<String> INITIALIZED = new HashSet<>();

	static class Root
	{
		static final boolean INIT = INITIALIZED.add("Root");

		FieldType field;

		Root(ConstructorType parameter)
		{
		}

		ReturnType method(ParameterType parameter, String other, int primitive)
		{
			return null;
		}
	}

	static class FieldType
	{
		static final boolean INIT = INITIALIZED.add("FieldType");

		// cycles have to terminate
		Root root;
		Nested nested;
	}

	static class Nested
	{
		static final boolean INIT = INITIALIZED.add("Nested");
	}

	static class ConstructorType
	{
		static final boolean INIT = INITIALIZED.add("ConstructorType");
	}

	static class ReturnType
	{
		static final boolean INIT = INITIALIZED.add("ReturnType");
	}

	static class ParameterType
	{
		static final boolean INIT = INITIALIZED.add("ParameterType");
	}

	@Test
	public void testLoadsReferencedClassesWithoutInitializingThem()
	{
		// missing classes are skipped
		List<String> names = Arrays.asList(getClass().getName() + "$Missing", getClass().getName() + "$Root");
		Set<Class<?>> loaded = PluginClassPreloader.preload(getClass().getClassLoader(), names);

		assertEquals(ImmutableSet.of(Root.class, FieldType.class, Nested.class, ConstructorType.class, ReturnType.class, ParameterType.class), loaded);
		assertTrue(INITIALIZED.toString(), INITIALIZED.isEmpty());

		// check that initialization is observable
		new Nested();
		assertEquals(ImmutableSet.of("Nested"), INITIALIZED);
	}

	@Test
	public void testExternalOnlyLoadsClassesFromThePlugin()
	{
		ClassLoader parent = getClass().getClassLoader();
		Set<Class<?>> own = ImmutableSet.of(Root.class, FieldType.class, Nested.class, ConstructorType.class);
		ClassLoader plugin = new ClassLoader(parent)
		{
			@Override
			protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException
			{
				if (own.stream().noneMatch(c -> c.getName().equals(name)))
				{
					return super.loadClass(name, resolve);
				}

				Class<?> loaded = findLoadedClass(name);
				if (loaded != null)
				{
					return loaded;
				}

				try (InputStream in = parent.getResourceAsStream(name.replace('.', '/') + ".class"))
				{
					byte[] bytes = ByteStreams.toByteArray(in);
					return defineClass(name, bytes, 0, bytes.length);
				}
				catch (IOException e)
				{
					throw new ClassNotFoundException(name, e);
				}
			}
		};

		Set<Class<?>> loaded = PluginClassPreloader.preloadExternal(plugin, Collections.singletonList(Root.class.getName()));

		// the return and parameter types come from the parent
		assertEquals(own.stream().map(Class::getName).collect(Collectors.toSet()),
			loaded.stream().map(Class::getName).collect(Collectors.toSet()));
		for (Class<?> clazz : loaded)
		{
			assertSame(plugin, clazz.getClassLoader());
		}
	}
}
