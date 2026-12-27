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

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Throwables;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import com.google.common.hash.Hashing;
import com.google.common.hash.HashingInputStream;
import com.google.common.io.Files;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.gson.Gson;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.RuneLite;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ExternalPluginsChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginClassPreloader;
import net.runelite.client.plugins.PluginInstantiationException;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.SplashScreen;
import net.runelite.client.util.CountingInputStream;
import net.runelite.client.util.Text;
import net.runelite.client.util.VerificationException;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Singleton
@Slf4j
public class ExternalPluginManager
{
	private static final String PLUGIN_LIST_KEY = "externalPlugins";
	/**
	 * Reading jars mostly waits for files to open, so this doesn't depend on the number of processors
	 */
	private static final int JAR_THREADS = 4;
	private static Class<? extends Plugin>[] builtinExternals = null;

	@Inject
	@Named("safeMode")
	private boolean safeMode;

	private final ConfigManager configManager;
	private final ExternalPluginClient externalPluginClient;
	private final ScheduledExecutorService executor;
	private final PluginManager pluginManager;
	private final EventBus eventBus;
	private final OkHttpClient okHttpClient;
	private final Gson gson;

	private final AtomicReference<FutureTask<PluginHubManifest.ManifestLite>> prefetchedManifest = new AtomicReference<>();
	private final AtomicReference<Map<PluginHubManifest.JarData, Future<byte[]>>> prefetchedJars = new AtomicReference<>();

	@Inject
	private ExternalPluginManager(
		ConfigManager configManager,
		ExternalPluginClient externalPluginClient,
		ScheduledExecutorService executor,
		PluginManager pluginManager,
		EventBus eventBus,
		OkHttpClient okHttpClient,
		Gson gson
	)
	{
		this.configManager = configManager;
		this.externalPluginClient = externalPluginClient;
		this.executor = executor;
		this.pluginManager = pluginManager;
		this.eventBus = eventBus;
		this.okHttpClient = okHttpClient;
		this.gson = gson;

		executor.scheduleWithFixedDelay(() -> externalPluginClient.submitPlugins(getInstalledExternalPlugins()),
			new Random().nextInt(60), 180, TimeUnit.MINUTES);
	}

	/**
	 * Start downloading the manifest which {@link #loadExternalPlugins} needs, and then reading and
	 * checking the jars of the installed plugins, so that it can be done while the core plugins are loading. The
	 * configuration must be loaded first.
	 */
	public void prefetchManifest()
	{
		List<String> installedIDs = getInstalledExternalPlugins();
		if (safeMode || installedIDs.isEmpty())
		{
			// the manifest won't be used
			return;
		}

		FutureTask<PluginHubManifest.ManifestLite> task = new FutureTask<>(() ->
		{
			PluginHubManifest.ManifestLite manifest = externalPluginClient.downloadManifestLite();
			prefetchedJars.set(readJars(manifest, installedIDs));
			return manifest;
		});
		prefetchedManifest.set(task);

		Thread thread = new Thread(task, "Plugin hub manifest");
		thread.setDaemon(true);
		thread.start();
	}

	/**
	 * Get the prefetched manifest, or download it if there isn't one. A prefetched manifest is only used once
	 * so that later refreshes see changes to the hub.
	 */
	@VisibleForTesting
	PluginHubManifest.ManifestLite getManifest() throws IOException, VerificationException
	{
		FutureTask<PluginHubManifest.ManifestLite> task = prefetchedManifest.getAndSet(null);
		if (task == null)
		{
			return externalPluginClient.downloadManifestLite();
		}

		try
		{
			return task.get();
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
			throw new IOException(e);
		}
		catch (ExecutionException e)
		{
			Throwables.throwIfInstanceOf(e.getCause(), IOException.class);
			Throwables.throwIfInstanceOf(e.getCause(), VerificationException.class);
			Throwables.throwIfUnchecked(e.getCause());
			throw new IOException(e);
		}
	}

	/**
	 * Start reading and checking the jars of the installed plugins on background threads
	 */
	private static Map<PluginHubManifest.JarData, Future<byte[]>> readJars(PluginHubManifest.ManifestLite manifest, List<String> installedIDs)
	{
		Set<String> installed = new HashSet<>(installedIDs);
		Map<PluginHubManifest.JarData, Future<byte[]>> jars = new HashMap<>();
		ExecutorService pool = createJarPool();
		for (PluginHubManifest.JarData jarData : manifest.getJars())
		{
			if (installed.contains(jarData.getInternalName()))
			{
				jars.put(jarData, pool.submit(() -> touchAndRead(jarData)));
			}
		}
		pool.shutdown();
		return jars;
	}

	private static ExecutorService createJarPool()
	{
		return Executors.newFixedThreadPool(JAR_THREADS,
			new ThreadFactoryBuilder().setNameFormat("Plugin hub jar %d").setDaemon(true).build());
	}

	/**
	 * Open a jar. Nothing from the jar is run.
	 *
	 * @param jar the checked contents of the jar, or null if it was just downloaded
	 * @return null if the jar isn't valid
	 */
	@Nullable
	private PluginHubClassLoader openJar(PluginHubManifest.JarData jarData, @Nullable byte[] jar) throws IOException
	{
		if (jar == null)
		{
			jar = jarData.readValid();
		}
		return jar == null ? null : new PluginHubClassLoader(jarData, jar, gson);
	}

	/**
	 * Load the classes of an opened plugin without initializing them, so nothing from the jar is run
	 */
	private static void preloadClasses(Future<PluginHubClassLoader> future)
	{
		try
		{
			PluginHubClassLoader cl = future.get();
			if (cl != null)
			{
				PluginClassPreloader.preloadExternal(cl, Arrays.asList(cl.getStub().getPlugins()));
			}
		}
		catch (InterruptedException | ExecutionException | RuntimeException e)
		{
			// loading the plugin hits the same error and reports it
			log.debug("unable to preload external plugin classes", e);
		}
	}

	@Nullable
	private static byte[] touchAndRead(PluginHubManifest.JarData jarData)
	{
		jarData.getJarFile().setLastModified(System.currentTimeMillis());
		return jarData.readValid();
	}

	/**
	 * Get the checked contents of a jar, from the background threads if they have it
	 *
	 * @return null if the jar has to be downloaded
	 */
	@Nullable
	@VisibleForTesting
	static byte[] getJar(PluginHubManifest.JarData jarData, @Nullable Map<PluginHubManifest.JarData, Future<byte[]>> jars)
	{
		Future<byte[]> jar = jars == null ? null : jars.get(jarData);
		if (jar != null)
		{
			try
			{
				return jar.get();
			}
			catch (InterruptedException e)
			{
				Thread.currentThread().interrupt();
			}
			catch (ExecutionException e)
			{
				log.warn("Unable to read external plugin \"{}\"", jarData.getInternalName(), e);
			}
		}

		return touchAndRead(jarData);
	}

	public void loadExternalPlugins() throws PluginInstantiationException
	{
		refreshPlugins();

		if (builtinExternals != null)
		{
			// builtin external's don't actually have a manifest or a separate classloader...
			pluginManager.loadPlugins(Lists.newArrayList(builtinExternals), null);
		}
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged profileChanged)
	{
		executor.submit(this::refreshPlugins);
	}

	private void refreshPlugins()
	{
		if (safeMode)
		{
			log.debug("External plugins are disabled in safe mode!");
			return;
		}

		Set<String> builtinExternalClasses = new HashSet<>();
		if (builtinExternals != null)
		{
			for (Class<? extends Plugin> pluginClass : builtinExternals)
			{
				builtinExternalClasses.add(pluginClass.getName());
			}
		}

		Multimap<PluginHubManifest.JarData, Plugin> loadedExternalPlugins = HashMultimap.create();
		for (Plugin p : pluginManager.getPlugins())
		{
			PluginHubManifest.JarData m = getJarData(p.getClass());
			if (m != null)
			{
				loadedExternalPlugins.put(m, p);
			}
		}

		List<String> installedIDs = getInstalledExternalPlugins();
		if (installedIDs.isEmpty() && loadedExternalPlugins.isEmpty())
		{
			return;
		}

		boolean startup = SplashScreen.isOpen();
		try
		{
			double splashStart = startup ? .60 : 0;
			double splashLength = startup ? .10 : 1;
			if (!startup)
			{
				SplashScreen.init();
			}

			Instant now = Instant.now();
			Instant keepAfter = now.minus(3, ChronoUnit.DAYS);

			SplashScreen.stage(splashStart, null, "Downloading external plugins");
			Set<PluginHubManifest.JarData> externalPlugins = new HashSet<>();
			// the checked contents of the jars which don't have to be downloaded
			Map<PluginHubManifest.JarData, byte[]> jars = new HashMap<>();

			RuneLite.PLUGINS_DIR.mkdirs();

			try
			{
				PluginHubManifest.ManifestLite manifest = getManifest();
				Map<PluginHubManifest.JarData, Future<byte[]>> prefetched = prefetchedJars.getAndSet(null);
				Map<String, PluginHubManifest.JarData> manifests = manifest.getJars()
					.stream().collect(ImmutableMap.toImmutableMap(PluginHubManifest.JarData::getInternalName, Function.identity()));

				Set<PluginHubManifest.JarData> needsDownload = new HashSet<>();
				Set<File> keep = new HashSet<>();

				for (String name : installedIDs)
				{
					PluginHubManifest.JarData jarData = manifests.get(name);
					if (jarData != null)
					{
						externalPlugins.add(jarData);

						boolean valid;
						if (loadedExternalPlugins.containsKey(jarData))
						{
							// this only needs the file for the next start
							jarData.getJarFile().setLastModified(now.toEpochMilli());
							valid = jarData.isValid();
						}
						else
						{
							byte[] jar = getJar(jarData, prefetched);
							valid = jar != null;
							if (valid)
							{
								jars.put(jarData, jar);
							}
						}

						if (valid)
						{
							keep.add(jarData.getJarFile());
						}
						else
						{
							needsDownload.add(jarData);
						}
					}
				}

				// delete old plugins
				File[] files = RuneLite.PLUGINS_DIR.listFiles();
				if (files != null)
				{
					for (File fi : files)
					{
						if (!keep.contains(fi) && fi.lastModified() < keepAfter.toEpochMilli())
						{
							fi.delete();
						}
					}
				}

				int toDownload = needsDownload.stream().mapToInt(PluginHubManifest.JarData::getJarSize).sum();
				int downloaded = 0;

				for (PluginHubManifest.JarData jarData : needsDownload)
				{
					HttpUrl url = externalPluginClient.getJarURL(jarData);

					try (Response res = okHttpClient.newCall(new Request.Builder().url(url).build()).execute())
					{
						int fdownloaded = downloaded;
						downloaded += jarData.getJarSize();
						HashingInputStream his = new HashingInputStream(Hashing.sha256(),
							new CountingInputStream(res.body().byteStream(), i ->
								SplashScreen.stage(splashStart + (splashLength * .2), splashStart + (splashLength * .8),
									null, "Downloading " + jarData.getDisplayName(),
									i + fdownloaded, toDownload, true)));
						Files.asByteSink(jarData.getJarFile()).writeFrom(his);
						if (!PluginHubManifest.HASH_ENCODER.encodeToString(his.hash().asBytes()).equals(jarData.getJarHash()))
						{
							throw new VerificationException("Plugin " + jarData.getInternalName() + " didn't match its hash");
						}
					}
					catch (IOException | VerificationException e)
					{
						externalPlugins.remove(jarData);
						log.error("Unable to download external plugin \"{}\"", jarData.getInternalName(), e);
					}
				}
			}
			catch (IOException | VerificationException e)
			{
				log.error("Unable to download external plugins", e);
				return;
			}

			SplashScreen.stage(splashStart + (splashLength * .8), null, "Starting external plugins");

			// TODO(abex): make sure the plugins get fully removed from the scheduler/eventbus/other managers (iterate and check classloader)
			Set<PluginHubManifest.JarData> add = new HashSet<>();
			for (PluginHubManifest.JarData jarData : externalPlugins)
			{
				if (loadedExternalPlugins.removeAll(jarData).size() <= 0)
				{
					add.add(jarData);
				}
			}
			// list of loaded external plugins that aren't in the manifest
			Collection<Plugin> remove = loadedExternalPlugins.values();

			for (Plugin p : remove)
			{
				log.info("Stopping external plugin \"{}\"", p.getClass());
				try
				{
					SwingUtilities.invokeAndWait(() ->
					{
						try
						{
							pluginManager.stopPlugin(p);
						}
						catch (Exception e)
						{
							throw new RuntimeException(e);
						}
					});
				}
				catch (InterruptedException | InvocationTargetException e)
				{
					log.warn("Unable to stop external plugin \"{}\"", p.getClass().getName(), e);
				}
				pluginManager.remove(p);
			}

			// open the jars in the background, but load the plugins from them one at a time and in order
			Map<PluginHubManifest.JarData, Future<PluginHubClassLoader>> opened = new LinkedHashMap<>();
			ExecutorService pool = createJarPool();
			for (PluginHubManifest.JarData jarData : add)
			{
				byte[] jar = jars.remove(jarData);
				opened.put(jarData, pool.submit(() -> openJar(jarData, jar)));
			}
			// once those are all taken, get ahead of the loading and starting of the plugins
			for (Future<PluginHubClassLoader> future : opened.values())
			{
				pool.submit(() -> preloadClasses(future));
			}
			pool.shutdown();

			for (PluginHubManifest.JarData jarData : add)
			{
				PluginHubClassLoader cl = null;
				Throwable openFailure = null;
				try
				{
					cl = opened.get(jarData).get();
				}
				catch (InterruptedException e)
				{
					openFailure = e;
				}
				catch (ExecutionException e)
				{
					openFailure = e.getCause();
				}

				// I think this can't happen, but just in case
				if (cl == null && openFailure == null)
				{
					log.warn("Invalid plugin for validated manifest: {}", jarData);
					continue;
				}

				log.info("Loading external plugin \"{}\" jar \"{}\"", jarData.getInternalName(), jarData.getJarHash());

				List<Plugin> newPlugins = null;
				try
				{
					if (openFailure != null)
					{
						throw openFailure;
					}

					if (Arrays.stream(cl.getStub().getPlugins()).anyMatch(builtinExternalClasses::contains))
					{
						log.debug("Skipping loading \"{}\" from hub as a conflicting builtin external is present", jarData.getInternalName());
						continue;
					}

					List<Class<?>> clazzes = new ArrayList<>();
					for (String className : cl.getStub().getPlugins())
					{
						clazzes.add(cl.loadClass(className));
					}

					List<Plugin> newPlugins2 = newPlugins = pluginManager.loadPlugins(clazzes, null);
					if (!startup)
					{
						pluginManager.loadDefaultPluginConfiguration(newPlugins);

						SwingUtilities.invokeAndWait(() ->
						{
							try
							{
								for (Plugin p : newPlugins2)
								{
									pluginManager.startPlugin(p);
								}
							}
							catch (PluginInstantiationException e)
							{
								throw new RuntimeException(e);
							}
						});
					}
				}
				catch (ThreadDeath e)
				{
					throw e;
				}
				catch (Throwable e)
				{
					log.warn("Unable to start or load external plugin \"{}\"", jarData.getInternalName(), e);
					if (newPlugins != null)
					{
						for (Plugin p : newPlugins)
						{
							try
							{
								SwingUtilities.invokeAndWait(() ->
								{
									try
									{
										pluginManager.stopPlugin(p);
									}
									catch (Exception e2)
									{
										throw new RuntimeException(e2);
									}
								});
							}
							catch (InterruptedException | InvocationTargetException e2)
							{
								log.info("Unable to fully stop plugin \"{}\"", jarData.getInternalName(), e2);
							}
							pluginManager.remove(p);
						}
					}
				}
			}

			if (!startup)
			{
				eventBus.post(new ExternalPluginsChanged());
			}
		}
		finally
		{
			if (!startup)
			{
				SplashScreen.stop();
			}
		}
	}

	public List<String> getInstalledExternalPlugins()
	{
		String externalPluginsStr = configManager.getConfiguration(RuneLiteConfig.GROUP_NAME, PLUGIN_LIST_KEY);
		return Text.fromCSV(externalPluginsStr == null ? "" : externalPluginsStr);
	}

	public void install(String key)
	{
		Set<String> plugins = new HashSet<>(getInstalledExternalPlugins());
		if (plugins.add(key))
		{
			configManager.setConfiguration(RuneLiteConfig.GROUP_NAME, PLUGIN_LIST_KEY, Text.toCSV(plugins));
			executor.submit(this::refreshPlugins);
		}
	}

	public void remove(String key)
	{
		Set<String> plugins = new HashSet<>(getInstalledExternalPlugins());
		if (plugins.remove(key))
		{
			configManager.setConfiguration(RuneLiteConfig.GROUP_NAME, PLUGIN_LIST_KEY, Text.toCSV(plugins));
			executor.submit(this::refreshPlugins);
		}
	}

	public void update()
	{
		executor.submit(this::refreshPlugins);
	}

	@Nullable
	public static PluginHubManifest.JarData getJarData(Class<? extends Plugin> plugin)
	{
		ClassLoader cl = plugin.getClassLoader();
		if (cl instanceof PluginHubClassLoader)
		{
			PluginHubClassLoader ecl = (PluginHubClassLoader) cl;
			return ecl.getJarData();
		}
		return null;
	}

	@Nullable
	public static PluginHubManifest.DisplayData getDisplayData(Class<? extends Plugin> plugin)
	{
		ClassLoader cl = plugin.getClassLoader();
		if (cl instanceof PluginHubClassLoader)
		{
			PluginHubClassLoader ecl = (PluginHubClassLoader) cl;
			return ecl.getStub();
		}
		return null;
	}

	@Nullable
	public static String getInternalName(Class<? extends Plugin> plugin)
	{
		PluginHubManifest.JarData jd = getJarData(plugin);
		return jd == null ? null : jd.getInternalName();
	}

	public static void loadBuiltin(Class<? extends Plugin>... plugins)
	{
		boolean assertsEnabled = false;
		assert (assertsEnabled = true);
		if (!assertsEnabled)
		{
			throw new RuntimeException("Assertions are not enabled, add '-ea' to your VM options. Enabling assertions during development catches undefined behavior and incorrect API usage.");
		}

		builtinExternals = plugins;
	}
}
