package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class MarkerSnapshotCacheTest {
	private static final long TTL = 500_000_000L;

	@Test
	void cachesWaypointsAndAllVariantsSeparately() {
		MarkerSnapshotCache cache = new MarkerSnapshotCache(TTL);
		Object atlas = new Object();

		MarkerSnapshotCache.Snapshot waypoints = cache.get(0L, atlas, false, snapshot -> {
			snapshot.add(1.0, 2.0, null, -1, false);
		});
		MarkerSnapshotCache.Snapshot all = cache.get(0L, atlas, true, snapshot -> {
			snapshot.add(1.0, 2.0, null, -1, false);
			snapshot.add(3.0, 4.0, null, 0x112233, true);
		});

		assertEquals(1, waypoints.count);
		assertEquals(2, all.count);
		assertEquals(0x112233, all.accentRgb[1]);
		assertSame(waypoints, cache.get(10L, atlas, false, snapshot -> {
			throw new AssertionError("cached waypoint snapshot must not rebuild");
		}));
	}

	@Test
	void invalidatesOnAtlasIdentityChange() {
		MarkerSnapshotCache cache = new MarkerSnapshotCache(TTL);
		Object first = new Object();
		Object second = new Object();
		AtomicInteger builds = new AtomicInteger();

		cache.get(0L, first, false, snapshot -> {
			builds.incrementAndGet();
			snapshot.add(1.0, 1.0, null, -1, false);
		});
		MarkerSnapshotCache.Snapshot secondSnapshot = cache.get(10L, second, false, snapshot -> {
			builds.incrementAndGet();
			snapshot.add(2.0, 2.0, null, -1, false);
		});
		assertEquals(2.0, secondSnapshot.x[0]);
		cache.get(20L, first, false, snapshot -> {
			builds.incrementAndGet();
			snapshot.add(1.0, 1.0, null, -1, false);
		});

		assertEquals(3, builds.get());
	}

	@Test
	void ttlExpiresAndRebuilds() {
		MarkerSnapshotCache cache = new MarkerSnapshotCache(100L);
		Object atlas = new Object();
		AtomicInteger builds = new AtomicInteger();

		MarkerSnapshotCache.Snapshot first = cache.get(0L, atlas, false, snapshot -> {
			builds.incrementAndGet();
			snapshot.add(1.0, 1.0, null, -1, false);
		});
		assertSame(first, cache.get(99L, atlas, false, snapshot -> {
			throw new AssertionError("must be cached before ttl");
		}));
		MarkerSnapshotCache.Snapshot rebuilt = cache.get(100L, atlas, false, snapshot -> {
			builds.incrementAndGet();
			snapshot.add(5.0, 5.0, null, -1, false);
		});

		assertEquals(2, builds.get());
		assertEquals(5.0, rebuilt.x[0]);
	}

	@Test
	void reusesArraysWhenGrowing() {
		MarkerSnapshotCache cache = new MarkerSnapshotCache(10L);
		Object atlas = new Object();
		MarkerSnapshotCache.Snapshot grown = cache.get(0L, atlas, false, snapshot -> {
			for (int i = 0; i < 10; i++) snapshot.add(i, i, null, -1, false);
		});
		double[] xs = grown.x;
		double[] zs = grown.z;

		MarkerSnapshotCache.Snapshot smaller = cache.get(10L, atlas, false, snapshot -> {
			for (int i = 0; i < 3; i++) snapshot.add(i, i, null, -1, false);
		});

		assertEquals(3, smaller.count);
		assertSame(xs, smaller.x);
		assertSame(zs, smaller.z);
	}
}
