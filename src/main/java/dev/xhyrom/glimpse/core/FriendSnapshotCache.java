package dev.xhyrom.glimpse.core;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

public final class FriendSnapshotCache {
	public record Entry(UUID uuid, double x, double z) {
	}

	private final long ttlNanos;
	private Object key;
	private List<Entry> entries = List.of();
	private long builtAtNanos;
	private boolean valid;

	public FriendSnapshotCache(long ttlNanos) {
		this.ttlNanos = Math.max(0L, ttlNanos);
	}

	public List<Entry> get(long nowNanos, Object key, Supplier<List<Entry>> supplier) {
		if (!valid || !Objects.equals(key, this.key) || nowNanos - builtAtNanos >= ttlNanos) {
			this.key = key;
			this.entries = supplier.get();
			this.builtAtNanos = nowNanos;
			this.valid = true;
		}
		return entries;
	}

	public void invalidate() {
		valid = false;
		entries = List.of();
	}
}
