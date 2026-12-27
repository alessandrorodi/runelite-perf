/*
 * Copyright (c) 2026, runelite-perf contributors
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
package perflab.sim;

import java.lang.reflect.Modifier;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.implementation.ExceptionMethod;
import net.bytebuddy.implementation.StubMethod;
import net.bytebuddy.matcher.ElementMatchers;

/**
 * Completes the partial {@code Sim*} classes. RuneLite's interfaces have hundreds of methods that
 * differ between refs, so each Sim class implements only what the workloads call and the rest throw.
 * <p>
 * The result is an ordinary class whose getters the JIT inlines. A mock or {@code Proxy} would
 * add reflective dispatch to every getter and end up dominating the measurement.
 */
public final class Stubs
{
	private static final ConcurrentMap<Class<?>, Class<?>> GENERATED = new ConcurrentHashMap<>();

	private Stubs()
	{
	}

	public static <T> T create(Class<T> partial)
	{
		try
		{
			return partial.cast(GENERATED.computeIfAbsent(partial, Stubs::generate).getDeclaredConstructor().newInstance());
		}
		catch (ReflectiveOperationException e)
		{
			throw new IllegalStateException("cannot instantiate " + partial, e);
		}
	}

	/**
	 * A subclass of {@code base} whose {@code type} methods do nothing and return null or zero. For
	 * code that only needs something to hold on to, such as plugin constructors.
	 */
	public static <T> T inert(Class<?> base, Class<T> type)
	{
		try
		{
			return type.cast(new ByteBuddy()
				.subclass(base)
				.implement(type)
				.method(ElementMatchers.isAbstract())
				.intercept(StubMethod.INSTANCE)
				.make()
				.load(Stubs.class.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
				.getLoaded()
				.getDeclaredConstructor()
				.newInstance());
		}
		catch (ReflectiveOperationException e)
		{
			throw new IllegalStateException(e);
		}
	}

	private static Class<?> generate(Class<?> partial)
	{
		if (!Modifier.isAbstract(partial.getModifiers()))
		{
			return partial;
		}
		return new ByteBuddy()
			.subclass(partial)
			.modifiers(Modifier.PUBLIC | Modifier.FINAL)
			.method(ElementMatchers.isAbstract())
			.intercept(ExceptionMethod.throwing(UnsupportedOperationException.class, "not simulated"))
			.make()
			.load(partial.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
			.getLoaded();
	}
}
