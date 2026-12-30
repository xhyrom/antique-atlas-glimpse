package dev.xhyrom.glimpse.core;

import java.util.function.Supplier;

/**
 * Caches a value for a fixed time span so per-frame rendering does not rebuild
 * expensive snapshots (for example the landmark list) every frame.
 */
public final class ThrottledCache<T> {
	private final long ttlNanos;
	private T value;
	private long refreshedAtNanos;
	private boolean valid;

	public ThrottledCache(long ttlNanos) {
		this.ttlNanos = ttlNanos;
	}

	public T get(long nowNanos, Supplier<T> supplier) {
		if (!valid || nowNanos - refreshedAtNanos >= ttlNanos) {
			value = supplier.get();
			refreshedAtNanos = nowNanos;
			valid = true;
		}
		return value;
	}

	public void invalidate() {
		valid = false;
		value = null;
	}
}
