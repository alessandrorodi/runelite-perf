/*
 * Copyright (c) 2017, Adam <Adam@sigterm.info>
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
package net.runelite.client.config;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.ReflectUtil;

/**
 * Invocation handler shared by all proxies of one config interface.
 */
@Slf4j
class ConfigInvocationHandler implements InvocationHandler
{
	private static final MethodType DEFAULT_GETTER_TYPE = MethodType.methodType(Object.class, Object.class);

	/**
	 * A value read during a generation. Immutable, so it can be published by a plain volatile write.
	 */
	private static class CachedValue
	{
		private final Object generation;
		private final Object value;

		private CachedValue(Object generation, Object value)
		{
			this.generation = generation;
			this.value = value;
		}
	}

	/**
	 * A config getter. Everything except the cached value is derived from the interface, and so
	 * survives invalidation.
	 */
	private static class Getter
	{
		private final String group;
		private final String key;
		private final String wholeKey;
		private final Type type;
		private final boolean hasDefault;
		private MethodHandle defaultMethod; // racy lazy init; method handles are immutable
		private volatile CachedValue cached;

		private Getter(String group, String key, Method method)
		{
			this.group = group;
			this.key = key;
			this.wholeKey = ConfigManager.getWholeKey(group, null, key);
			this.type = method.getGenericReturnType();
			this.hasDefault = method.isDefault();
		}
	}

	private final ConfigManager manager;
	private final Class<?> iface;
	private final Map<Method, Getter> getters = new ConcurrentHashMap<>();

	ConfigInvocationHandler(ConfigManager manager, Class<?> iface)
	{
		this.manager = manager;
		this.iface = iface;
	}

	@Override
	public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
	{
		if (args == null)
		{
			Getter getter = getters.get(method);
			if (getter != null)
			{
				return get(proxy, method, getter);
			}
		}

		if ("toString".equals(method.getName()) && args == null)
		{
			return iface.getSimpleName();
		}

		if ("hashCode".equals(method.getName()) && args == null)
		{
			return System.identityHashCode(proxy);
		}

		if ("equals".equals(method.getName()) && args != null && args.length == 1)
		{
			return proxy == args[0];
		}

		ConfigGroup group = iface.getAnnotation(ConfigGroup.class);
		ConfigItem item = method.getAnnotation(ConfigItem.class);

		if (group == null)
		{
			log.warn("Configuration proxy class {} has no @ConfigGroup!", proxy.getClass());
			return null;
		}

		if (item == null)
		{
			log.warn("Configuration method {} has no @ConfigItem!", method);
			return null;
		}

		if (args == null)
		{
			Getter getter = new Getter(group.value(), item.keyName(), method);
			Getter existing = getters.putIfAbsent(method, getter);
			return get(proxy, method, existing != null ? existing : getter);
		}
		else
		{
			// Setting a configuration value

			if (args.length != 1)
			{
				throw new RuntimeException("Invalid number of arguments to configuration method");
			}

			Object newValue = args[0];

			Class<?> type = method.getParameterTypes()[0];
			Object oldValue = manager.getConfiguration(group.value(), item.keyName(), type);

			if (Objects.equals(oldValue, newValue))
			{
				// nothing to do
				return null;
			}

			if (method.isDefault())
			{
				Object defaultValue = callDefaultMethod(proxy, method, args);

				if (Objects.equals(newValue, defaultValue))
				{
					// Just unset if it goes back to the default
					manager.unsetConfiguration(group.value(), item.keyName());
					return null;
				}
			}

			if (newValue == null)
			{
				manager.unsetConfiguration(group.value(), item.keyName());
			}
			else
			{
				String newValueStr = manager.objectToString(newValue);
				manager.setConfiguration(group.value(), item.keyName(), newValueStr);
			}
			return null;
		}
	}

	private Object get(Object proxy, Method method, Getter getter) throws Throwable
	{
		// This must be read before the configuration is. If the configuration changes while the value is
		// being computed, the value is then stored under a generation which has already ended.
		final Object generation = manager.getGeneration();

		CachedValue cached = getter.cached;
		if (cached != null && cached.generation == generation)
		{
			return cached.value;
		}

		Object value;
		String str = manager.getConfigurationByWholeKey(getter.wholeKey);
		if (str == null)
		{
			value = getter.hasDefault ? callDefaultGetter(proxy, method, getter) : null;
		}
		else
		{
			// Convert value to return type
			try
			{
				value = manager.stringToObject(str, getter.type);
			}
			catch (Exception e)
			{
				log.warn("Unable to unmarshal {}.{} ", getter.group, getter.key, e);
				return getter.hasDefault ? callDefaultGetter(proxy, method, getter) : null;
			}
		}

		getter.cached = new CachedValue(generation, value);
		return value;
	}

	private static Object callDefaultGetter(Object proxy, Method method, Getter getter) throws Throwable
	{
		MethodHandle handle = getter.defaultMethod;
		if (handle == null)
		{
			getter.defaultMethod = handle = unreflectDefault(method).asType(DEFAULT_GETTER_TYPE);
		}
		return handle.invokeExact(proxy);
	}

	static Object callDefaultMethod(Object proxy, Method method, Object[] args) throws Throwable
	{
		return unreflectDefault(method)
			.bindTo(proxy)
			.invokeWithArguments(args);
	}

	private static MethodHandle unreflectDefault(Method method) throws IllegalAccessException
	{
		Class<?> declaringClass = method.getDeclaringClass();
		return ReflectUtil.privateLookupIn(declaringClass)
			.unreflectSpecial(method, declaringClass);
	}
}
