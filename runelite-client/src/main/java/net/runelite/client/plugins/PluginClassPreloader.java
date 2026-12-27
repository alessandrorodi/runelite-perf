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
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import lombok.extern.slf4j.Slf4j;

/**
 * Loads plugin classes, and the classes they refer to, ahead of time.
 * <p>
 * The classes are loaded and linked but never initialized, so no static initializer runs on the calling
 * thread, or any earlier than it otherwise would.
 */
@Slf4j
public class PluginClassPreloader
{
	private static final String CLIENT_PACKAGE = "net.runelite.client.";

	private PluginClassPreloader()
	{
	}

	public static void preload()
	{
		try
		{
			ClassLoader classLoader = PluginClassPreloader.class.getClassLoader();
			preload(classLoader, CorePluginScanner.findPluginClassNames(classLoader, PluginManager.PLUGIN_PACKAGE));
		}
		catch (IOException e)
		{
			// the plugin manager hits the same error and reports it
			log.debug("unable to preload plugin classes", e);
		}
	}

	/**
	 * Load the core plugin classes, and the client classes which their members refer to
	 */
	static Set<Class<?>> preload(ClassLoader classLoader, Collection<String> classNames)
	{
		return preload(classLoader, classNames, clazz -> clazz.getName().startsWith(CLIENT_PACKAGE));
	}

	/**
	 * Load the classes of a plugin with its own class loader, and the classes from the same loader which their
	 * members refer to
	 */
	public static Set<Class<?>> preloadExternal(ClassLoader classLoader, Collection<String> classNames)
	{
		return preload(classLoader, classNames, clazz -> clazz.getClassLoader() == classLoader);
	}

	private static Set<Class<?>> preload(ClassLoader classLoader, Collection<String> classNames, Predicate<Class<?>> filter)
	{
		Set<Class<?>> seen = new HashSet<>();
		Deque<Class<?>> queue = new ArrayDeque<>();
		for (String name : classNames)
		{
			try
			{
				add(Class.forName(name, false, classLoader), filter, seen, queue);
			}
			catch (ClassNotFoundException | LinkageError e)
			{
				log.debug("unable to preload {}", name, e);
			}
		}

		for (Class<?> clazz; (clazz = queue.poll()) != null; )
		{
			try
			{
				// Guice and the event bus reflect on these, and the results are cached by the class
				for (Field field : clazz.getDeclaredFields())
				{
					add(field.getType(), filter, seen, queue);
				}
				for (Constructor<?> constructor : clazz.getDeclaredConstructors())
				{
					addParameters(constructor, filter, seen, queue);
				}
				for (Method method : clazz.getDeclaredMethods())
				{
					add(method.getReturnType(), filter, seen, queue);
					addParameters(method, filter, seen, queue);
				}
			}
			catch (LinkageError e)
			{
				log.debug("unable to preload members of {}", clazz, e);
			}
		}
		return seen;
	}

	private static void addParameters(Executable executable, Predicate<Class<?>> filter, Set<Class<?>> seen, Deque<Class<?>> queue)
	{
		for (Class<?> type : executable.getParameterTypes())
		{
			add(type, filter, seen, queue);
		}
	}

	private static void add(Class<?> clazz, Predicate<Class<?>> filter, Set<Class<?>> seen, Deque<Class<?>> queue)
	{
		if (filter.test(clazz) && seen.add(clazz))
		{
			queue.add(clazz);
		}
	}
}
