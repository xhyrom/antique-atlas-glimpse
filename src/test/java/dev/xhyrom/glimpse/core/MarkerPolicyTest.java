package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkerPolicyTest {
	@Test
	void waypointClampsToEdge() {
		assertTrue(MarkerPolicy.waypointClamped(4.0, 50.0, 10.0, 10.0, 100.0, 100.0, 8.0));
		assertTrue(MarkerPolicy.waypointClamped(50.0, 115.0, 10.0, 10.0, 100.0, 100.0, 8.0));
		assertFalse(MarkerPolicy.waypointClamped(50.0, 50.0, 10.0, 10.0, 100.0, 100.0, 8.0));
		assertFalse(MarkerPolicy.waypointClamped(18.0, 18.0, 10.0, 10.0, 100.0, 100.0, 8.0));
	}

	@Test
	void structureMarkerOutsideViewportIsCulled() {
		assertFalse(MarkerPolicy.structureVisible(5.0, 50.0, 10.0, 10.0, 100.0, 100.0, 8.0));
		assertFalse(MarkerPolicy.structureVisible(50.0, 120.0, 10.0, 10.0, 100.0, 100.0, 8.0));
	}

	@Test
	void structureMarkerInsideViewportIsShown() {
		assertTrue(MarkerPolicy.structureVisible(50.0, 50.0, 10.0, 10.0, 100.0, 100.0, 8.0));
		assertTrue(MarkerPolicy.structureVisible(18.0, 18.0, 10.0, 10.0, 100.0, 100.0, 8.0));
		assertTrue(MarkerPolicy.structureVisible(102.0, 102.0, 10.0, 10.0, 100.0, 100.0, 8.0));
	}
}
