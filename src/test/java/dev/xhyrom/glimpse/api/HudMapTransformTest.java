package dev.xhyrom.glimpse.api;

import dev.xhyrom.glimpse.core.HudMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HudMapTransformTest {
	private static final double EPS = 1e-9;

	@Test
	void projectMatchesRotatedMapTransform() {
		HudViewport viewport = new HudViewport(0, 0, 100, 50, 50, 10, 20, 2.0, 90.0);
		HudMapTransform transform = new HudMapTransform(viewport);

		HudMath.Point point = transform.project(11, 21);
		// dx=1,dz=1 scaled by 2 -> (2,2); rotated 90 degrees -> (-2,2)
		assertEquals(48.0, point.x(), EPS);
		assertEquals(52.0, point.y(), EPS);

		HudMath.Point second = transform.project(10, 20);
		assertEquals(50.0, second.x(), EPS);
		assertEquals(50.0, second.y(), EPS);
	}
}
