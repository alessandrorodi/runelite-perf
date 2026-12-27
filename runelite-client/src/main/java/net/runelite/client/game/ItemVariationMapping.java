/*
 * Copyright (c) 2018, Ron Young <https://github.com/raiyni>
 * All rights reserved.
 *
 *  Redistribution and use in source and binary forms, with or without
 *  modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *     list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *     this list of conditions and the following disclaimer in the documentation
 *     and/or other materials provided with the distribution.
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

package net.runelite.client.game;

import com.google.common.primitives.Ints;
import com.google.gson.stream.JsonReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;

/**
 * Converts variation items to it's base item counterparts
 */
public class ItemVariationMapping
{
	/**
	 * Base item id by item id. Ids at or past the end have no variations.
	 */
	private static final int[] BASE_IDS;

	/**
	 * Position in {@link #VARIATIONS} of the group of a base item id, by item id. 0 if the id isn't a base item.
	 */
	private static final int[] GROUPS;

	/**
	 * Item ids of each group, prefixed by the size of the group. The base item is last in its group.
	 */
	private static final int[] VARIATIONS;

	static
	{
		int[] baseIds = new int[0];
		int[] groups = new int[0];
		int[] variations = new int[16384];
		// 0 is used for ids without a group
		int length = 1;

		try (InputStream in = ItemVariationMapping.class.getResourceAsStream("/item_variations.json");
			JsonReader reader = new JsonReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			reader.beginObject();
			while (reader.hasNext())
			{
				reader.nextName();
				reader.beginArray();

				final int base = reader.nextInt();
				final int group = length++;
				while (reader.hasNext())
				{
					variations = Ints.ensureCapacity(variations, length + 2, length);
					variations[length++] = reader.nextInt();
				}
				variations = Ints.ensureCapacity(variations, length + 2, length);
				variations[length++] = base;
				variations[group] = length - group - 1;
				reader.endArray();

				final int size = Ints.max(Arrays.copyOfRange(variations, group + 1, length)) + 1;
				if (size > baseIds.length)
				{
					baseIds = grow(baseIds, size);
					groups = Arrays.copyOf(groups, baseIds.length);
				}

				for (int i = group + 1; i < length; ++i)
				{
					final int id = variations[i];
					if (baseIds[id] != id || groups[id] != 0)
					{
						throw new IllegalStateException("item " + id + " has multiple base items");
					}
					baseIds[id] = base;
				}
				groups[base] = group;
			}
			reader.endObject();
		}
		catch (IOException e)
		{
			throw new RuntimeException(e);
		}

		BASE_IDS = baseIds;
		GROUPS = groups;
		VARIATIONS = Arrays.copyOf(variations, length);
	}

	/**
	 * Get base item id for provided variation item id.
	 *
	 * @param itemId the item id
	 * @return the base item id
	 */
	public static int map(int itemId)
	{
		return itemId >= 0 && itemId < BASE_IDS.length ? BASE_IDS[itemId] : itemId;
	}

	/**
	 * Get item ids for provided variation item id.
	 *
	 * @param itemId the item id
	 * @return the item ids
	 */
	public static Collection<Integer> getVariations(int itemId)
	{
		final int group = itemId >= 0 && itemId < GROUPS.length ? GROUPS[itemId] : 0;
		if (group == 0)
		{
			return Collections.singletonList(itemId);
		}
		return Collections.unmodifiableList(Ints.asList(VARIATIONS).subList(group + 1, group + 1 + VARIATIONS[group]));
	}

	private static int[] grow(int[] baseIds, int size)
	{
		final int[] grown = Arrays.copyOf(baseIds, Math.max(size, baseIds.length * 2));
		for (int i = baseIds.length; i < grown.length; ++i)
		{
			grown[i] = i;
		}
		return grown;
	}
}
