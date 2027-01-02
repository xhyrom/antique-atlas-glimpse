package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class FriendSnapshotCacheTest {
	private static final long TTL = 500_000_000L;
	private static final UUID ID = new UUID(0, 1);

	@Test
	void cachesWithinTtl() {
		FriendSnapshotCache cache = new FriendSnapshotCache(TTL);
		AtomicInteger calls = new AtomicInteger();
		List<FriendSnapshotCache.Entry> first = cache.get(0L, "world", () -> {
			calls.incrementAndGet();
			return List.of(new FriendSnapshotCache.Entry(ID, 1.0, 2.0));
		});
		List<FriendSnapshotCache.Entry> second = cache.get(499_999_999L, "world", () -> {
			throw new AssertionError("must be cached inside ttl");
		});
		assertEquals(1, calls.get());
		assertSame(first, second);
	}

	@Test
	void refreshesAfterTtl() {
		FriendSnapshotCache cache = new FriendSnapshotCache(TTL);
		AtomicInteger calls = new AtomicInteger();
		cache.get(0L, "world", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		cache.get(TTL, "world", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		assertEquals(2, calls.get());
	}

	@Test
	void invalidatesOnKeyChange() {
		FriendSnapshotCache cache = new FriendSnapshotCache(TTL);
		AtomicInteger calls = new AtomicInteger();
		cache.get(0L, "world_a", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		cache.get(10L, "world_b", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		cache.get(20L, "world_a", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		assertEquals(3, calls.get());
	}

	@Test
	void emptySupplierStillCached() {
		FriendSnapshotCache cache = new FriendSnapshotCache(TTL);
		AtomicInteger calls = new AtomicInteger();
		cache.get(0L, "world", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		cache.get(100L, "world", () -> {
			calls.incrementAndGet();
			return List.of();
		});
		assertEquals(1, calls.get());
	}
}
