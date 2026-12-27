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
import com.google.common.hash.HashingInputStream;
import com.google.common.io.Files;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.SplashScreen;
import net.runelite.client.util.CountingInputStream;
import net.runelite.client.util.VerificationException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Reads and checks the jars of installed plugins on a few threads, and downloads the ones which are missing
 * or out of date.
 */
@Slf4j
@RequiredArgsConstructor
class PluginHubJarFetcher
{
	/**
	 * This mostly waits for files to open and for the network, so it doesn't depend on the number of processors
	 */
	static final int THREADS = 4;

	private final OkHttpClient okHttpClient;
	private final ExternalPluginClient externalPluginClient;

	private final ExecutorService readers = createPool("Plugin hub jar %d");
	private final ExecutorService downloaders = createPool("Plugin hub download %d");
	private final Map<PluginHubManifest.JarData, Future<byte[]>> jars = new HashMap<>();

	// guarded by this
	private int downloaded;
	private int toDownload;
	private boolean showProgress;
	private double progressStart;
	private double progressEnd;

	private static ExecutorService createPool(String name)
	{
		ThreadPoolExecutor pool = new ThreadPoolExecutor(THREADS, THREADS, 1, TimeUnit.SECONDS, new LinkedBlockingQueue<>(),
			new ThreadFactoryBuilder().setNameFormat(name).setDaemon(true).build());
		pool.allowCoreThreadTimeOut(true);
		return pool;
	}

	/**
	 * Start reading a jar, and then downloading it if it isn't valid. Each jar is only fetched once.
	 *
	 * @return the checked contents of the jar, which are null if the file changed right after it was downloaded.
	 * Fails if the jar can't be downloaded.
	 */
	synchronized Future<byte[]> fetch(PluginHubManifest.JarData jarData)
	{
		return jars.computeIfAbsent(jarData, j ->
		{
			Future<byte[]> read = readers.submit(() -> read(jarData));
			return downloaders.submit(() ->
			{
				byte[] jar = null;
				try
				{
					jar = read.get();
				}
				catch (ExecutionException e)
				{
					log.warn("Unable to read external plugin \"{}\"", jarData.getInternalName(), e);
				}
				return jar != null ? jar : download(jarData);
			});
		});
	}

	@Nullable
	private byte[] read(PluginHubManifest.JarData jarData)
	{
		jarData.getJarFile().setLastModified(System.currentTimeMillis());
		byte[] jar = jarData.readValid();
		if (jar == null)
		{
			synchronized (this)
			{
				toDownload += jarData.getJarSize();
			}
		}
		return jar;
	}

	@Nullable
	private byte[] download(PluginHubManifest.JarData jarData) throws IOException, VerificationException
	{
		Request request = new Request.Builder().url(externalPluginClient.getJarURL(jarData)).build();
		try (Response res = okHttpClient.newCall(request).execute())
		{
			int[] last = {0};
			HashingInputStream his = new HashingInputStream(Hashing.sha256(),
				new CountingInputStream(res.body().byteStream(), read ->
				{
					addProgress(jarData, read - last[0]);
					last[0] = read;
				}));
			Files.asByteSink(jarData.getJarFile()).writeFrom(his);
			if (!PluginHubManifest.HASH_ENCODER.encodeToString(his.hash().asBytes()).equals(jarData.getJarHash()))
			{
				throw new VerificationException("Plugin " + jarData.getInternalName() + " didn't match its hash");
			}
		}

		// this checks what is actually in the file
		return jarData.readValid();
	}

	private synchronized void addProgress(PluginHubManifest.JarData jarData, int bytes)
	{
		downloaded += bytes;
		if (showProgress)
		{
			SplashScreen.stage(progressStart, progressEnd, null, "Downloading " + jarData.getDisplayName(),
				downloaded, toDownload, true);
		}
	}

	/**
	 * Show the downloads on the splash screen from now on. Until then it belongs to whatever else is loading.
	 */
	synchronized void showProgress(double start, double end)
	{
		showProgress = true;
		progressStart = start;
		progressEnd = end;
	}
}
