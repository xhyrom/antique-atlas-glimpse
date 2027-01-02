package dev.xhyrom.glimpse.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class FixedLruCache<K, V> {
	private final Map<K, V> map;

	public FixedLruCache(int capacity) {
		this(capacity, null);
	}

	public FixedLruCache(int capacity, Consumer<K> onEvict) {
		int cap = Math.max(1, capacity);
		this.map = new LinkedHashMap<>(16, 0.75F, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
				if (size() > cap) {
					if (onEvict != null) onEvict.accept(eldest.getKey());
					return true;
				}
				return false;
			}
		};
	}

	public V get(K key) {
		return map.get(key);
	}

	public void put(K key, V value) {
		map.put(key, value);
	}

	public int size() {
		return map.size();
	}

	public void clear() {
		map.clear();
	}
}
