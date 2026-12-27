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
package net.runelite.client.util;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.core.spi.FilterReply;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

public class DeduplicationFilterTest
{
	private static final Marker DEDUPLICATE = MarkerFactory.getMarker("DEDUPLICATE");

	private final DeduplicationFilter filter = new DeduplicationFilter();
	private Logger logger;

	@Before
	public void before()
	{
		logger = new LoggerContext().getLogger("test");
		logger.setLevel(Level.INFO);
	}

	@Test
	public void testRepeatedErrorIsLoggedOnce()
	{
		assertEquals(FilterReply.NEUTRAL, log(1));
		assertEquals(FilterReply.DENY, log(1));
		assertEquals(FilterReply.DENY, log(1));
	}

	@Test
	public void testManyRepeatingErrors()
	{
		// overlays which fail do so in the same order in every frame
		for (int frame = 0; frame < 5; frame++)
		{
			for (int error = 0; error < 30; error++)
			{
				assertEquals(frame == 0 ? FilterReply.NEUTRAL : FilterReply.DENY, log(error));
			}
		}
	}

	@Test
	public void testNewErrorsReplaceOldOnes()
	{
		for (int error = 0; error < 1000; error++)
		{
			log(error);
		}

		// two recent errors must not evict each other
		assertEquals(FilterReply.NEUTRAL, log(1000));
		assertEquals(FilterReply.NEUTRAL, log(1001));
		assertEquals(FilterReply.DENY, log(1000));
		assertEquals(FilterReply.DENY, log(1001));

		// the oldest one is forgotten
		assertEquals(FilterReply.NEUTRAL, log(0));
	}

	@Test
	public void testOtherMessagesPass()
	{
		Exception ex = error(1);
		for (int i = 0; i < 3; i++)
		{
			assertEquals(FilterReply.NEUTRAL, filter.decide(null, logger, Level.WARN, "message", null, ex));
			assertEquals(FilterReply.NEUTRAL, filter.decide(DEDUPLICATE, logger, Level.WARN, "message", null, null));
		}
	}

	private FilterReply log(int line)
	{
		return filter.decide(DEDUPLICATE, logger, Level.WARN, "message", null, error(line));
	}

	private static Exception error(int line)
	{
		Exception ex = new Exception();
		ex.setStackTrace(new StackTraceElement[]{new StackTraceElement("Overlay", "render", "Overlay.java", line)});
		return ex;
	}
}
