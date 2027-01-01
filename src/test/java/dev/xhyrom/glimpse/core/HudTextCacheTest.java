package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

class HudTextCacheTest {
	private static final HudTextCache.Measurer MEASURER = new HudTextCache.Measurer() {
		@Override
		public int width(String text) {
			return text.length();
		}

		@Override
		public String trim(String text, int maxWidth) {
			return text.length() <= maxWidth ? text : text.substring(0, Math.max(0, maxWidth));
		}
	};

	@Test
	void coordinateStringReusedForSameBlockPos() {
		HudTextCache cache = new HudTextCache();
		String first = cache.coordinates(10, 64, -20, MEASURER);
		String same = cache.coordinates(10, 64, -20, MEASURER);
		assertSame(first, same);
		assertEquals("10, 64, -20", first);
		assertEquals(first.length(), cache.coordinateWidth());

		String moved = cache.coordinates(11, 64, -20, MEASURER);
		assertNotSame(first, moved);
	}

	@Test
	void badgeStringReusedForSameTextAndWidth() {
		HudTextCache cache = new HudTextCache();
		Object key = new Object();
		String first = cache.badge(key, 96, "Caves at Y -31", MEASURER);
		String same = cache.badge(key, 96, "Caves at Y -31", MEASURER);
		assertSame(first, same);
		assertEquals("Caves at Y -31", first);
		assertEquals(first.length(), cache.badgeWidth());
	}

	@Test
	void rebuildsWhenBadgeTextChanges() {
		HudTextCache cache = new HudTextCache();
		Object key = new Object();
		String first = cache.badge(key, 96, "Caves at Y -31", MEASURER);
		String changed = cache.badge(key, 96, "Caves at Y -27", MEASURER);
		assertNotSame(first, changed);
		assertEquals("Caves at Y -27", changed);
	}
}
