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

import com.google.gson.Gson;
import com.google.inject.Guice;
import com.google.inject.name.Names;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.ScheduledExecutorService;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.util.VerificationException;
import okhttp3.OkHttpClient;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ExternalPluginManagerTest
{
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
