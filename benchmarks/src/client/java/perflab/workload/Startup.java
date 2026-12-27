/*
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
package perflab.workload;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.util.Modules;
import java.awt.Component;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.runelite.api.Client;
import net.runelite.client.RuneLite;
import net.runelite.client.RuneLiteModule;
import net.runelite.client.RuntimeConfig;
import net.runelite.client.RuntimeConfigLoader;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import okhttp3.OkHttpClient;
import perflab.sim.Reflect;
import perflab.sim.Stubs;

/**
 * The parts of client startup that load plugins, with the client's real injector, configuration
 * and plugin manager. The game client is an inert stub, HTTP always fails, and settings live in the
 * lab's work folder. No plugin's {@code startUp} runs, because many need a window or a live client.
 */
public final class Startup
{
	static
	{
		// Every JVM starts with no saved settings. Sharing a folder would let one version load what the other saved.
		try
		{
			Path home = Files.createTempDirectory(Paths.get(System.getProperty("user.home")), "jvm");
			System.setProperty("user.home", home.toString());
			if (!RuneLite.RUNELITE_DIR.toPath().startsWith(home))
			{
				throw new IllegalStateException("RuneLite read user.home before the lab could redirect it");
			}
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
	}

	private EventBus eventBus;
	private ConfigManager configManager;
	private PluginManager pluginManager;

	static Injector injector(Client client)
	{
		OkHttpClient offline = new OkHttpClient.Builder()
			.addInterceptor(chain ->
			{
				throw new IOException("the lab is offline");
			})
			.build();
		RuntimeConfigLoader runtimeConfig = new RuntimeConfigLoader(offline)
		{
			@Override
			public RuntimeConfig get()
			{
				return new RuntimeConfig();
			}
		};
		return Guice.createInjector(Modules
			.override(new RuneLiteModule(offline, () -> null, runtimeConfig, false, false, true,
				RuneLite.DEFAULT_SESSION_FILE, null, null, false, false))
			.with(binder -> binder.bind(Client.class).toInstance(client)));
	}

	public void createInjector() throws ReflectiveOperationException
	{
		Injector injector = injector(Stubs.inert(Component.class, Client.class));
		RuneLite.setInjector(injector);
		eventBus = injector.getInstance(EventBus.class);
		configManager = injector.getInstance(ConfigManager.class);
		configManager.load();
		Object moduleFactory = Reflect.construct(Class.forName("net.runelite.client.plugins.PluginModuleFactory"));
		pluginManager = Reflect.construct(PluginManager.class, false, false, eventBus, null, configManager, null, moduleFactory);
	}

	public void loadCorePlugins() throws Exception
	{
		pluginManager.loadCorePlugins();
	}

	/**
	 * Load generated plugins one at a time, as the client loads external ones.
	 */
	public void loadExternalPlugins(int count) throws Exception
	{
		for (int i = 0; i < count; i++)
		{
			Class<?> plugin = Class.forName(String.format("perflab.plugins.p%03d.Plugin%03d", i, i));
			pluginManager.loadPlugins(Collections.singletonList(plugin), null);
		}
	}

	public void configureAndRegister()
	{
		pluginManager.loadDefaultPluginConfiguration(null);
		register();
	}

	/**
	 * Subscribe every loaded plugin's event handlers.
	 */
	public void register()
	{
		for (Plugin plugin : pluginManager.getPlugins())
		{
			eventBus.register(plugin);
		}
	}

	/**
	 * @return the loaded plugins and every setting, sorted because load order is not specified
	 */
	public Map<String, String> state()
	{
		Map<String, String> out = new TreeMap<>();
		for (Plugin plugin : pluginManager.getPlugins())
		{
			out.put("plugin " + plugin.getClass().getName(), "");
		}
		for (String key : configManager.getConfigurationKeys(""))
		{
			int dot = key.indexOf('.');
			out.put("config " + key, configManager.getConfiguration(key.substring(0, dot), key.substring(dot + 1)));
		}
		return out;
	}
}
