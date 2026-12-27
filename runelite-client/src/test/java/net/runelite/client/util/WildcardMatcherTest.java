/*
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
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

import static net.runelite.client.util.WildcardMatcher.matches;
import java.util.Random;
import java.util.regex.Pattern;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class WildcardMatcherTest
{
	@Test
	public void testMatches()
	{
		assertTrue(matches("rune*", "rune pouch"));
		assertTrue(matches("rune*", "Rune pouch"));
		assertFalse(matches("Abyssal whip", "Adamant dagger"));
		assertTrue(matches("rune*", "Runeite Ore"));
		assertTrue(matches("Abyssal whip", "Abyssal whip"));
		assertTrue(matches("string $ with special character", "string $ with special character"));
	}

	@Test
	public void testMatchesLikeRegex()
	{
		// a small alphabet makes repeated and overlapping matches common
		final String alphabet = "aaAbB**.$\\\n\u00e9\u00c9\u0130\u212a";
		Random random = new Random(1);
		int matched = 0;
		for (int i = 0; i < 200_000; i++)
		{
			String pattern = randomString(random, alphabet, 7);
			String text = randomString(random, alphabet, 9);
			boolean expected = Pattern.compile(toRegex(pattern)).matcher(text).matches();
			assertEquals(pattern + " on " + text, expected, matches(pattern, text));
			matched += expected ? 1 : 0;
		}
		assertTrue(matched > 1000);
	}

	private static String toRegex(String pattern)
	{
		StringBuilder regex = new StringBuilder("(?i)");
		for (String part : pattern.split("(?<=\\*)|(?=\\*)"))
		{
			regex.append(part.equals("*") ? ".*" : Pattern.quote(part));
		}
		return regex.toString();
	}

	private static String randomString(Random random, String alphabet, int maxLength)
	{
		StringBuilder sb = new StringBuilder();
		for (int i = random.nextInt(maxLength + 1); i > 0; i--)
		{
			sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
		}
		return sb.toString();
	}
}
