package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FixedLruCacheTest {
	@Test
	void evictsLeastRecentlyUsed() {
		FixedLruCache<String, Integer> cache = new FixedLruCache<>(2);
		cache.put("a", 1);
		cache.put("b", 2);
		cache.put("c", 3);

		assertNull(cache.get("a"));
		assertEquals(2, cache.get("b"));
		assertEquals(3, cache.get("c"));
	}

	@Test
	void getRefreshesAccessOrder() {
		List<String> evicted = new ArrayList<>();
		FixedLruCache<String, Integer> cache = new FixedLruCache<>(2, key -> evicted.add(key));
		cache.put("a", 1);
		cache.put("b", 2);
		assertEquals(1, cache.get("a"));
		cache.put("c", 3);

		assertEquals(List.of("b"), evicted);
		assertEquals(1, cache.get("a"));
		assertEquals(3, cache.get("c"));
	}
}
