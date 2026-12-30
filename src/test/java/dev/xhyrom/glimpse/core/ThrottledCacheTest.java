package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThrottledCacheTest {
	@Test
	void reusesValueUntilTtlExpiresAndRefreshesAfterInvalidation() {
		ThrottledCache<String> cache = new ThrottledCache<>(100L);
		AtomicInteger calls = new AtomicInteger();
		java.util.function.Supplier<String> supplier = () -> "v" + calls.incrementAndGet();

		assertEquals("v1", cache.get(1_000L, supplier));
		assertEquals("v1", cache.get(1_099L, supplier));
		assertEquals(1, calls.get());

		assertEquals("v2", cache.get(1_100L, supplier));
		assertEquals(2, calls.get());

		cache.invalidate();
		assertEquals("v3", cache.get(1_150L, supplier));
		assertEquals(3, calls.get());
	}
}
