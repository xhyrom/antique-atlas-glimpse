package dev.xhyrom.glimpse.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudVisibilityTest {
	@Test
	void onlyRendersInCleanGameplay() {
		assertTrue(HudVisibility.shouldRender(true, true, false, false, false));
		assertFalse(HudVisibility.shouldRender(false, true, false, false, false));
		assertFalse(HudVisibility.shouldRender(true, false, false, false, false));
		assertFalse(HudVisibility.shouldRender(true, true, true, false, false));
		assertFalse(HudVisibility.shouldRender(true, true, false, true, false));
		assertFalse(HudVisibility.shouldRender(true, true, false, false, true));
	}
}
