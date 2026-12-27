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

import com.google.common.hash.Hashing;
import com.google.common.util.concurrent.Futures;
import com.google.gson.Gson;
import com.google.inject.Guice;
import com.google.inject.name.Names;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.ScheduledExecutorService;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.util.VerificationException;
import okhttp3.OkHttpClient;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ExternalPluginManagerTest
{
	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	@Mock
	@Bind
	private ConfigManager configManager;

	@Mock
	@Bind
	private ExternalPluginClient externalPluginClient;

	@Mock
	@Bind
	private ScheduledExecutorService executor;

	@Mock
	@Bind
	private PluginManager pluginManager;

	@Mock
	@Bind
	private EventBus eventBus;

	@Mock
	@Bind
	private OkHttpClient okHttpClient;

	@Bind
	private Gson gson = new Gson();

	private final PluginHubManifest.ManifestLite first = new PluginHubManifest.ManifestLite();
	private final PluginHubManifest.ManifestLite second = new PluginHubManifest.ManifestLite();

	private ExternalPluginManager create(boolean safeMode)
	{
		return Guice.createInjector(
			BoundFieldModule.of(this),
			binder -> binder.bindConstant().annotatedWith(Names.named("safeMode")).to(safeMode)
		).getInstance(ExternalPluginManager.class);
	}

	private void install(String plugins)
	{
		when(configManager.getConfiguration(RuneLiteConfig.GROUP_NAME, "externalPlugins")).thenReturn(plugins);
	}

	@Test
	public void testPrefetchedManifestIsUsedOnce() throws Exception
	{
		install("a,b");
		first.setJars(Collections.emptyList());
		when(externalPluginClient.downloadManifestLite()).thenReturn(first, second);

		ExternalPluginManager manager = create(false);
		manager.prefetchManifest();
		verify(externalPluginClient, timeout(5000)).downloadManifestLite();

		assertSame(first, manager.getManifest());
		verify(externalPluginClient, times(1)).downloadManifestLite();

		assertSame(second, manager.getManifest());
		verify(externalPluginClient, times(2)).downloadManifestLite();
	}

	@Test
	public void testDownloadsWithoutPrefetch() throws Exception
	{
		when(externalPluginClient.downloadManifestLite()).thenReturn(first);
		assertSame(first, create(false).getManifest());
	}

	@Test
	public void testFailedPrefetchIsReportedAndNotReused() throws Exception
	{
		install("a");
		VerificationException verification = new VerificationException("bad signature");
		IOException io = new IOException("offline");
		RuntimeException runtime = new RuntimeException("bad json");
		when(externalPluginClient.downloadManifestLite())
			.thenThrow(verification)
			.thenThrow(io)
			.thenThrow(runtime)
			.thenReturn(first);

		ExternalPluginManager manager = create(false);
		manager.prefetchManifest();
		assertSame(verification, expect(VerificationException.class, manager::getManifest));
		manager.prefetchManifest();
		assertSame(io, expect(IOException.class, manager::getManifest));
		manager.prefetchManifest();
		assertSame(runtime, expect(RuntimeException.class, manager::getManifest));

		assertSame(first, manager.getManifest());
	}

	@Test
	public void testNoRequestWithoutExternalPlugins() throws Exception
	{
		install(null);
		create(false).prefetchManifest();
		assertNoRequest();
	}

	@Test
	public void testNoRequestInSafeMode() throws Exception
	{
		create(true).prefetchManifest();
		assertNoRequest();
	}

	@Test
	public void testBackgroundCheckResultIsUsed() throws Exception
	{
		PluginHubManifest.JarData jar = mock(PluginHubManifest.JarData.class);
		assertTrue(ExternalPluginManager.isDownloaded(jar, Collections.singletonMap(jar, Futures.immediateFuture(true))));
		assertFalse(ExternalPluginManager.isDownloaded(jar, Collections.singletonMap(jar, Futures.immediateFuture(false))));
		verify(jar, never()).isValid();
	}

	@Test
	public void testChecksJarWithoutBackgroundResult() throws Exception
	{
		File file = createJar("{}");
		PluginHubManifest.JarData jar = jarData(file, hash(file));

		assertTrue(ExternalPluginManager.isDownloaded(jar, null));
		assertTrue(ExternalPluginManager.isDownloaded(jar, Collections.emptyMap()));
		assertTrue(ExternalPluginManager.isDownloaded(jar,
			Collections.singletonMap(jar, Futures.immediateFailedFuture(new IOException()))));

		Files.write(file.toPath(), new byte[]{1}, StandardOpenOption.APPEND);
		assertFalse(ExternalPluginManager.isDownloaded(jar, null));

		assertTrue(file.delete());
		assertFalse(ExternalPluginManager.isDownloaded(jar, null));
	}

	@Test
	public void testJarChangedAfterFirstCheckIsNotOpened() throws Exception
	{
		File file = createJar("{\"internalName\":\"a\",\"plugins\":[]}");
		PluginHubManifest.JarData jar = jarData(file, hash(file));
		ExternalPluginManager manager = create(false);

		assertTrue(ExternalPluginManager.isDownloaded(jar, null));
		try (PluginHubClassLoader cl = manager.openJar(jar))
		{
			assertEquals("a", cl.getStub().getInternalName());
		}

		// still a readable jar, but not the one from the manifest
		Files.write(file.toPath(), new byte[]{1}, StandardOpenOption.APPEND);
		assertNull(manager.openJar(jar));
	}

	private File createJar(String stub) throws IOException
	{
		File file = temporaryFolder.newFile();
		try (JarOutputStream out = new JarOutputStream(new FileOutputStream(file)))
		{
			out.putNextEntry(new JarEntry("runelite_plugin.json"));
			out.write(stub.getBytes(StandardCharsets.UTF_8));
		}
		return file;
	}

	private static String hash(File file) throws IOException
	{
		return PluginHubManifest.HASH_ENCODER.encodeToString(
			Hashing.sha256().hashBytes(Files.readAllBytes(file.toPath())).asBytes());
	}

	private static PluginHubManifest.JarData jarData(File file, String hash)
	{
		PluginHubManifest.JarData jar = new PluginHubManifest.JarData()
		{
			@Override
			File getJarFile()
			{
				return file;
			}
		};
		jar.setInternalName("a");
		jar.setJarHash(hash);
		return jar;
	}

	private static <T extends Throwable> T expect(Class<T> type, Callable<?> callable)
	{
		try
		{
			callable.call();
		}
		catch (Throwable e)
		{
			assertTrue(e.toString(), type.isInstance(e));
			return type.cast(e);
		}
		throw new AssertionError("expected " + type);
	}

	private void assertNoRequest() throws Exception
	{
		for (Thread thread : Thread.getAllStackTraces().keySet())
		{
			if (thread.getName().equals("Plugin hub manifest"))
			{
				thread.join();
			}
		}
		verify(externalPluginClient, never()).downloadManifestLite();
	}
}
