/*
 * Copyright (c) 2026, RuneLite Perf contributors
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

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.gameval.ItemID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ItemVariationMappingTest
{
	/**
	 * Compares every item id against mappings built directly from the parsed json
	 */
	@Test
	public void testMatchesJson() throws IOException
	{
		Map<String, List<Integer>> json;
		try (Reader reader = new InputStreamReader(ItemVariationMapping.class.getResourceAsStream("/item_variations.json"), StandardCharsets.UTF_8))
		{
			json = new Gson().fromJson(reader, new TypeToken<Map<String, List<Integer>>>()
			{
			}.getType());
		}

		Map<Integer, Integer> bases = new HashMap<>();
		Map<Integer, List<Integer>> groups = new HashMap<>();
		int max = 0;
		for (List<Integer> items : json.values())
		{
			int base = items.get(0);
			// the base item is ordered after its variations
			List<Integer> group = new ArrayList<>(items.subList(1, items.size()));
			group.add(base);
			groups.put(base, group);
			for (int id : items.subList(1, items.size()))
			{
				bases.put(id, base);
			}
			max = Math.max(max, Collections.max(items));
		}
		assertFalse(bases.isEmpty());

		for (int id = -10; id < max * 2 + 10; ++id)
		{
			assertEquals((int) bases.getOrDefault(id, id), ItemVariationMapping.map(id));
			assertEquals(groups.getOrDefault(id, Collections.singletonList(id)), ItemVariationMapping.getVariations(id));
		}
		assertEquals(Integer.MIN_VALUE, ItemVariationMapping.map(Integer.MIN_VALUE));
		assertEquals(Integer.MAX_VALUE, ItemVariationMapping.map(Integer.MAX_VALUE));
	}

	@Test
	public void testVariations()
	{
		Collection<Integer> variations = ItemVariationMapping.getVariations(ItemID.GRACEFUL_HOOD);
		assertTrue(variations.size() > 1);
		assertTrue(variations.contains(ItemID.GRACEFUL_HOOD));
		assertFalse(variations.contains(-1));
		assertFalse(variations.contains(null));
	}

	@Test(expected = UnsupportedOperationException.class)
	public void testVariationsAreImmutable()
	{
		ItemVariationMapping.getVariations(ItemID.GRACEFUL_HOOD).clear();
	}
}
