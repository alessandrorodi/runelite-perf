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
package net.runelite.client.eventbus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.Assert;
import org.junit.Test;

public class EventBusTest
{
	public static class EventA
	{
	}

	public static class EventB
	{
	}

	public static class EventC extends EventB
	{
	}

	private static final List<Object> CALLS = new ArrayList<>();

	public static class Low
	{
		@Subscribe(priority = -1)
		public void onEventA(EventA e)
		{
			CALLS.add(this);
		}
	}

	public static class Mid
	{
		@Subscribe
		public void onEventA(EventA e)
		{
			CALLS.add(this);
		}

		@Subscribe(priority = 1)
		private void onEventB(EventB e)
		{
			CALLS.add(this);
		}
	}

	// sorts before Mid by name at equal priority, and inherits its private subscriber
	public static class Alpha extends Mid
	{
	}

	public static class High
	{
		@Subscribe(priority = 2)
		public void onEventA(EventA e)
		{
			CALLS.add(this);
		}

		@Subscribe
		public void onEventB(EventB e)
		{
			CALLS.add(this);
		}
	}

	public static class SubclassSubscriber
	{
		@Subscribe
		public void onEventC(EventC e)
		{
		}
	}

	/** One expected subscription, kept in registration order. */
	private static class Expected
	{
		final Class<?> event;
		final Object object;
		final float priority;

		Expected(Class<?> event, Object object, float priority)
		{
			this.event = event;
			this.object = object;
			this.priority = priority;
		}
	}

	private static List<Expected> expected(Object o)
	{
		if (o instanceof Low)
		{
			return Collections.singletonList(new Expected(EventA.class, o, -1));
		}
		if (o instanceof Mid)
		{
			return Arrays.asList(new Expected(EventA.class, o, 0), new Expected(EventB.class, o, 1));
		}
		return Arrays.asList(new Expected(EventA.class, o, 2), new Expected(EventB.class, o, 0));
	}

	private static List<Object> post(EventBus bus, Object event)
	{
		CALLS.clear();
		bus.post(event);
		return new ArrayList<>(CALLS);
	}

	private static void assertSameObjects(List<Object> expected, List<Object> actual)
	{
		Assert.assertEquals(expected.size(), actual.size());
		for (int i = 0; i < expected.size(); ++i)
		{
			Assert.assertSame("call " + i, expected.get(i), actual.get(i));
		}
	}

	@Test
	public void testRandomizedOrderMatchesStableSort()
	{
		for (int seed = 0; seed < 50; ++seed)
		{
			Random random = new Random(seed);
			EventBus bus = new EventBus(t ->
			{
				throw new AssertionError(t);
			});
			List<Object> registered = new ArrayList<>();
			List<EventBus.Subscriber> lambdas = new ArrayList<>();
			List<Expected> model = new ArrayList<>();

			for (int step = 0; step < 100; ++step)
			{
				int op = random.nextInt(10);
				if (op < 5)
				{
					// the same object may be registered more than once
					Object o = !registered.isEmpty() && random.nextInt(5) == 0
						? registered.get(random.nextInt(registered.size()))
						: Arrays.asList(new Low(), new Mid(), new Alpha(), new High()).get(random.nextInt(4));
					bus.register(o);
					registered.add(o);
					model.addAll(expected(o));
				}
				else if (op < 7)
				{
					Consumer<EventA> consumer = new Consumer<>()
					{
						@Override
						public void accept(EventA e)
						{
							CALLS.add(this);
						}
					};
					float priority = random.nextInt(4) - 1;
					lambdas.add(bus.register(EventA.class, consumer, priority));
					model.add(new Expected(EventA.class, consumer, priority));
				}
				else if (op < 9 && !registered.isEmpty())
				{
					Object o = registered.get(random.nextInt(registered.size()));
					bus.unregister(o);
					registered.removeIf(r -> r == o);
					model.removeIf(m -> m.object == o);
				}
				else if (!lambdas.isEmpty())
				{
					EventBus.Subscriber sub = lambdas.remove(random.nextInt(lambdas.size()));
					bus.unregister(sub);
					model.removeIf(m -> m.object == sub.getObject());
				}

				for (Object event : new Object[]{new EventA(), new EventB()})
				{
					List<Object> want = model.stream()
						.filter(m -> m.event == event.getClass())
						.sorted(Comparator.comparingDouble((Expected m) -> m.priority).reversed()
							.thenComparing(m -> m.object.getClass().getName()))
						.map(m -> m.object)
						.collect(Collectors.toList());
					assertSameObjects(want, post(bus, event));
				}
			}
		}
	}

	@Test
	public void testChangesDuringPostApplyToNextPost()
	{
		EventBus bus = new EventBus();
		Mid mid = new Mid();
		Low added = new Low();
		bus.register(EventA.class, e ->
		{
			bus.unregister(mid);
			bus.register(added);
		}, 10);
		bus.register(mid);

		assertSameObjects(Collections.singletonList(mid), post(bus, new EventA()));
		Assert.assertSame(added, post(bus, new EventA()).get(0));
	}

	@Test
	public void testExceptionDoesNotStopDispatch()
	{
		AtomicReference<Throwable> caught = new AtomicReference<>();
		EventBus bus = new EventBus(caught::set);
		RuntimeException thrown = new RuntimeException();
		bus.register(EventA.class, e ->
		{
			throw thrown;
		}, 10);
		Mid mid = new Mid();
		bus.register(mid);

		assertSameObjects(Collections.singletonList(mid), post(bus, new EventA()));
		Assert.assertSame(thrown, caught.get());
	}

	@Test
	public void testRejectsSubclassOfSubscribedEventUntilUnregistered()
	{
		EventBus bus = new EventBus();
		High high = new High();
		bus.register(high);
		try
		{
			bus.register(new SubclassSubscriber());
			Assert.fail();
		}
		catch (IllegalArgumentException expected)
		{
			// EventC inherits from the subscribed EventB
		}

		bus.unregister(high);
		bus.register(new SubclassSubscriber());
	}

	@Test
	public void testConcurrentRegistrationNeverDropsStableSubscriber() throws InterruptedException
	{
		EventBus bus = new EventBus();
		int[] stableCalls = new int[1];
		bus.register(EventA.class, e -> ++stableCalls[0], 0);

		AtomicBoolean stop = new AtomicBoolean();
		Thread churn = new Thread(() ->
		{
			while (!stop.get())
			{
				EventBus.Subscriber sub = bus.register(EventA.class, e ->
				{
				}, 1);
				bus.unregister(sub);
			}
		});
		churn.start();
		int posts = 200_000;
		for (int i = 0; i < posts; ++i)
		{
			bus.post(new EventA());
		}
		stop.set(true);
		churn.join();
		Assert.assertEquals(posts, stableCalls[0]);
	}
}
