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

import com.google.common.hash.Hashing;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.runelite.client.util.VerificationException;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import okio.Buffer;
import org.junit.After;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PluginHubJarFetcherTest
{
	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private final MockWebServer server = new MockWebServer();
	private final Map<String, MockResponse> responses = new HashMap<>();
	private final AtomicInteger active = new AtomicInteger();
	private final AtomicInteger mostActive = new AtomicInteger();
	private volatile long delay;

	private PluginHubJarFetcher fetcher;

	@Before
	public void before() throws IOException
	{
		server.setDispatcher(new Dispatcher()
		{
			@Override
			public MockResponse dispatch(RecordedRequest request) throws InterruptedException
			{
				mostActive.accumulateAndGet(active.incrementAndGet(), Math::max);
				Thread.sleep(delay);
				active.decrementAndGet();
				return responses.get(request.getPath().substring(1));
			}
		});
		server.start();

		ExternalPluginClient client = mock(ExternalPluginClient.class);
		when(client.getJarURL(any())).thenAnswer(i ->
			server.url("/" + i.<PluginHubManifest.JarData>getArgument(0).getInternalName()));
		fetcher = new PluginHubJarFetcher(new OkHttpClient(), client);
	}

	@After
	public void after() throws IOException
	{
		server.shutdown();
	}

	@Test
	public void testValidJarIsNotDownloaded() throws Exception
	{
		byte[] bytes = bytes(1);
		PluginHubManifest.JarData jar = jar("a", bytes);
		Files.write(jar.getJarFile().toPath(), bytes);

		assertArrayEquals(bytes, fetcher.fetch(jar).get());
		assertEquals(0, server.getRequestCount());
	}

	@Test
	public void testMissingAndOutdatedJarsAreDownloaded() throws Exception
	{
		byte[] a = bytes(1);
		byte[] b = bytes(2);
		PluginHubManifest.JarData missing = jar("a", a);
		PluginHubManifest.JarData corrupt = jar("b", b);
		Files.write(corrupt.getJarFile().toPath(), bytes(3));
		respond("a", a);
		respond("b", b);

		Future<byte[]> first = fetcher.fetch(missing);
		assertSame(first, fetcher.fetch(missing));
		assertArrayEquals(a, first.get());
		assertArrayEquals(b, fetcher.fetch(corrupt).get());
		assertArrayEquals(a, Files.readAllBytes(missing.getJarFile().toPath()));
		assertArrayEquals(b, Files.readAllBytes(corrupt.getJarFile().toPath()));
		assertEquals(2, server.getRequestCount());
	}

	@Test
	public void testFailuresDontAffectOtherJars() throws Exception
	{
		byte[] bytes = bytes(1);
		respond("tampered", bytes(2));
		responses.put("missing", new MockResponse().setResponseCode(404));
		respond("cut", bytes);
		responses.get("cut").setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY);
		respond("good", bytes);

		Future<byte[]> tampered = fetcher.fetch(jar("tampered", bytes));
		Future<byte[]> missing = fetcher.fetch(jar("missing", bytes));
		Future<byte[]> cut = fetcher.fetch(jar("cut", bytes));
		Future<byte[]> good = fetcher.fetch(jar("good", bytes));

		assertTrue(failure(tampered) instanceof VerificationException);
		assertTrue(failure(missing) instanceof VerificationException);
		assertTrue(failure(cut) instanceof IOException);
		assertArrayEquals(bytes, good.get());
	}

	@Test
	public void testDownloadsAFewAtOnce() throws Exception
	{
		delay = 50;
		List<Future<byte[]>> futures = new ArrayList<>();
		for (int i = 0; i < 12; i++)
		{
			respond("p" + i, bytes(i));
			futures.add(fetcher.fetch(jar("p" + i, bytes(i))));
		}
		for (int i = 0; i < futures.size(); i++)
		{
			assertArrayEquals(bytes(i), futures.get(i).get(30, TimeUnit.SECONDS));
		}
		assertTrue(mostActive.get() > 1);
		assertFalse(mostActive.get() > PluginHubJarFetcher.THREADS);
	}

	private void respond(String name, byte[] bytes)
	{
		responses.put(name, new MockResponse().setBody(new Buffer().write(bytes)));
	}

	private static byte[] bytes(int seed)
	{
		byte[] bytes = new byte[100_000];
		new Random(seed).nextBytes(bytes);
		return bytes;
	}

	private PluginHubManifest.JarData jar(String name, byte[] bytes)
	{
		File file = new File(temporaryFolder.getRoot(), name);
		PluginHubManifest.JarData jar = new PluginHubManifest.JarData()
		{
			@Override
			File getJarFile()
			{
				return file;
			}
		};
		jar.setInternalName(name);
		jar.setJarSize(bytes.length);
		jar.setJarHash(PluginHubManifest.HASH_ENCODER.encodeToString(Hashing.sha256().hashBytes(bytes).asBytes()));
		return jar;
	}

	private static Throwable failure(Future<?> future) throws InterruptedException
	{
		try
		{
			future.get();
		}
		catch (ExecutionException e)
		{
			return e.getCause();
		}
		throw new AssertionError("expected a failure");
	}
}
