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

public class WildcardMatcher
{
	/**
	 * Check if the whole text matches a pattern, in which * matches any number of characters other than
	 * line terminators. The case of ASCII letters is ignored.
	 */
	public static boolean matches(String pattern, String text)
	{
		int p = 0;
		int t = 0;
		// the last wildcard, and where the text after it is currently assumed to start
		int wildcard = -1;
		int resume = 0;

		while (t < text.length())
		{
			if (p < pattern.length() && pattern.charAt(p) == '*')
			{
				wildcard = p++;
				resume = t;
			}
			else if (p < pattern.length() && toLower(pattern.charAt(p)) == toLower(text.charAt(t)))
			{
				p++;
				t++;
			}
			else if (wildcard != -1 && !isLineTerminator(text.charAt(resume)))
			{
				// let the wildcard match one more character. Earlier wildcards never need to be revisited,
				// since what follows them is already matched as early as possible.
				p = wildcard + 1;
				t = ++resume;
			}
			else
			{
				return false;
			}
		}

		while (p < pattern.length() && pattern.charAt(p) == '*')
		{
			p++;
		}
		return p == pattern.length();
	}

	private static char toLower(char c)
	{
		return c >= 'A' && c <= 'Z' ? (char) (c + ('a' - 'A')) : c;
	}

	private static boolean isLineTerminator(char c)
	{
		return c == '\n' || c == '\r' || c == '\u0085' || c == '\u2028' || c == '\u2029';
	}
}
