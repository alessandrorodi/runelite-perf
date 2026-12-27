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

import com.google.common.util.concurrent.Uninterruptibles;
import com.google.inject.Guice;
import com.google.inject.testing.fieldbinder.Bind;
import com.google.inject.testing.fieldbinder.BoundFieldModule;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Named;
import net.runelite.api.Client;
import net.runelite.client.RuneLite;
import net.runelite.client.account.SessionManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.RuneScapeProfileChanged;
import org.junit.Assert;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ConfigManagerTest
{
	@Mock
	@Bind
	EventBus eventBus;

	@Mock
	@Bind
	ScheduledExecutorService executor;

	@Mock
	@Bind
	RuneLiteConfig runeliteConfig;

	@Bind
	@Named("sessionfile")
	File sessionfile = RuneLite.DEFAULT_SESSION_FILE;

	@Bind
	@Named("profile")
	@Nullable
	String profile;

	@Mock
	@Bind
	Client client;

	@Mock
	@Bind
	ConfigClient configClient;

	@Mock
	@Bind
	SessionManager sessionManager;

	@Mock
	@Bind
	ProfileManager profileManager;

	@Inject
	ConfigManager manager;

	@Before
	public void before()
	{
		Guice.createInjector(BoundFieldModule.of(this)).injectMembers(this);

		ProfileManager.Lock lock = mock(ProfileManager.Lock.class);
		when(lock.createProfile(anyString())).thenAnswer(a ->
		{
			String name = a.getArgument(0);
			ConfigProfile profile = new ConfigProfile(System.nanoTime());
			profile.setName(name);
			return profile;
		});

		when(lock.createProfile(anyString(), anyLong())).thenAnswer(a ->
		{
			String name = a.getArgument(0);
			long id = a.getArgument(1);
			ConfigProfile profile = new ConfigProfile(id);
			profile.setName(name);
			return profile;
		});

		when(profileManager.lock()).thenReturn(lock);

		manager.load();
	}

	@Test
	public void testGetConfig() throws IOException
	{
		manager.setConfiguration("test", "key", "moo");

		TestConfig conf = manager.getConfig(TestConfig.class);
		Assert.assertEquals("moo", conf.key());
	}

	@Test
	public void testGetConfigDefault() throws IOException
	{
		TestConfig conf = manager.getConfig(TestConfig.class);
		Assert.assertEquals("default", conf.key());
	}

	@Test
	public void testSetConfig() throws IOException
	{
		TestConfig conf = manager.getConfig(TestConfig.class);
		conf.key("new value");

		Assert.assertEquals("new value", conf.key());
	}

	@Test
	public void testGetConfigDescriptor() throws IOException
	{
		TestConfig conf = manager.getConfig(TestConfig.class);
		ConfigDescriptor descriptor = manager.getConfigDescriptor(conf);
		Assert.assertEquals(2, descriptor.getItems().size());
	}

	@Test
	public void testResetNullDefaultConfig()
	{
		TestConfig conf = manager.getConfig(TestConfig.class);
		ConfigDescriptor descriptor = manager.getConfigDescriptor(conf);
		conf.nullDefaultKey("new value");

		manager.unsetConfiguration(descriptor.getGroup().value(), "nullDefaultKey");
		manager.setDefaultConfiguration(conf, false);
		Assert.assertNull(conf.nullDefaultKey());
	}

	@Test
	public void testCachedValuesFollowChanges()
	{
		CacheTestConfig conf = manager.getConfig(CacheTestConfig.class);
		CacheTestConfig other = manager.getConfig(CacheTestConfig.class);
		Assert.assertNotSame(conf, other);

		Assert.assertEquals(42, conf.number());
		manager.setConfiguration("cachetest", "number", "7");
		Assert.assertEquals(7, conf.number());
		Assert.assertEquals(7, other.number());
		manager.unsetConfiguration("cachetest", "number");
		Assert.assertEquals(42, conf.number());
		Assert.assertEquals(42, other.number());

		Assert.assertNull(conf.noDefault());
		manager.setConfiguration("cachetest", "noDefault", "set");
		Assert.assertEquals("set", conf.noDefault());

		// unparsable values fall back to the default
		manager.setConfiguration("cachetest", "number", "not a number");
		Assert.assertEquals(42, conf.number());
		Assert.assertEquals(42, conf.number());

		// a default which depends on a different key
		Assert.assertEquals(43, conf.derived());
		manager.setConfiguration("cachetest", "number", "10");
		Assert.assertEquals(11, conf.derived());
	}

	@Test
	public void testProxyObjectMethods()
	{
		CacheTestConfig conf = manager.getConfig(CacheTestConfig.class);
		CacheTestConfig other = manager.getConfig(CacheTestConfig.class);
		Assert.assertEquals("CacheTestConfig", conf.toString());
		Assert.assertEquals(System.identityHashCode(conf), conf.hashCode());
		Assert.assertEquals(conf, conf);
		Assert.assertNotEquals(conf, other);
	}

	/**
	 * A value which was computed before a change must not be cached after it.
	 */
	@Test(timeout = 10_000)
	public void testChangeDuringRead() throws Exception
	{
		CacheTestConfig conf = manager.getConfig(CacheTestConfig.class);
		CountDownLatch reading = new CountDownLatch(1);
		CountDownLatch changed = new CountDownLatch(1);
		CacheTestConfig.ON_SLOW_DEFAULT[0] = () ->
		{
			reading.countDown();
			Uninterruptibles.awaitUninterruptibly(changed);
		};

		try
		{
			Thread reader = new Thread(conf::slow);
			reader.start();
			reading.await();
			manager.setConfiguration("cachetest", "slow", "new");
			changed.countDown();
			reader.join();
		}
		finally
		{
			CacheTestConfig.ON_SLOW_DEFAULT[0] = null;
		}

		Assert.assertEquals("new", conf.slow());
	}

	/**
	 * The profile lock can be held by another client, so it must not be taken on the thread which posts the event.
	 */
	@Test
	public void testDefaultProfileIsSwitchedOnExecutor()
	{
		ConfigProfile active = new ConfigProfile(1);
		active.setActive(true);
		ConfigProfile other = new ConfigProfile(2);
		other.setDefaultForRsProfiles(Collections.singletonList("rsprofile.other"));
		ConfigProfile def = new ConfigProfile(3);
		def.setDefaultForRsProfiles(Collections.singletonList("rsprofile.test"));
		ProfileManager.Lock lock = mock(ProfileManager.Lock.class);
		when(lock.getProfiles()).thenReturn(Arrays.asList(active, other, def));
		when(profileManager.lock()).thenReturn(lock);
		clearInvocations(profileManager, executor);

		EventBus bus = new EventBus();
		bus.register(manager);
		bus.post(new RuneScapeProfileChanged(null, "rsprofile.test"));

		ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
		verify(executor).submit(task.capture());
		verify(profileManager, never()).lock();
		assertTrue(active.isActive());

		task.getValue().run();
		assertFalse(active.isActive());
		assertFalse(other.isActive());
		assertTrue(def.isActive());
		verify(lock).dirty();
		verify(lock).close();
	}

	@Test
	public void testKeySplitter()
	{
		for (String[] test : new String[][]
			{
				{"rsprofile", "rsprofile.123", "rsprofileThing"},
				{"rsprofile", null, "rsprofileThing"},
				{"foo", "rsprofile.123", "big.bad"},
				{"foo", null, "big.bad"},
				{"foo", "rsprofile.123", "456"},
				{"foo", null, "file.256"},
			})
		{
			String whole = ConfigManager.getWholeKey(test[0], test[1], test[2]);
			String[] split = ConfigManager.splitKey(whole);
			assertNotNull(split);
			Assert.assertEquals(split[0], test[0]);
			Assert.assertEquals(split[1], test[1]);
			Assert.assertEquals(split[2], test[2]);
		}
	}
}
