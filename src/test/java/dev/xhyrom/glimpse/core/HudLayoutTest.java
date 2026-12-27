package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HudLayoutTest {
	@Test
	void defaultLayoutAnchorsTopRight() {
		HudLayout layout = HudLayout.compute(320, 96, 8, 8, 8);
		assertEquals(new HudLayout.Rect(200, 8, 112, 112), layout.outer());
		assertEquals(new HudLayout.Rect(208, 16, 96, 96), layout.inner());
		assertEquals(256, layout.centerX());
		assertEquals(64, layout.centerY());
		assertEquals(96, layout.mapSize());
		assertEquals(320 - 8, layout.outer().right());
		assertEquals(8, layout.outer().y());
		assertEquals(layout.outer().bottom(), layout.inner().bottom() + 8);
	}

	@Test
	void frameMovesBelowStatusEffectIcons() {
		assertEquals(8, HudLayout.topOffset(8, false, false));
		assertEquals(27, HudLayout.topOffset(8, true, false));
		assertEquals(53, HudLayout.topOffset(8, false, true));
		assertEquals(53, HudLayout.topOffset(8, true, true));
		assertEquals(64, HudLayout.topOffset(64, true, true));

		HudLayout layout = HudLayout.compute(320, 96, 8, 8, 53);
		assertEquals(new HudLayout.Rect(200, 53, 112, 112), layout.outer());
		assertEquals(new HudLayout.Rect(208, 61, 96, 96), layout.inner());
		assertEquals(109, layout.centerY());
	}

	@Test
	void largerScreenAndMarginKeepFrameTopRight() {
		HudLayout layout = HudLayout.compute(854, 48, 16, 8, 16);
		assertEquals(new HudLayout.Rect(854 - 16 - 64, 16, 64, 64), layout.outer());
		assertEquals(new HudLayout.Rect(854 - 16 - 56, 24, 48, 48), layout.inner());
	}
}
