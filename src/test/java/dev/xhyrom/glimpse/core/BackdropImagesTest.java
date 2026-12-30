package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BackdropImagesTest {
	@Test
	void tileRepeatsSourceAcrossDestination() {
		int[] source = {1, 2, 3, 4}; // 2x2
		int[] tiled = BackdropImages.tile(source, 2, 2, 5, 3);

		assertEquals(15, tiled.length);
		assertEquals(1, tiled[0]);
		assertEquals(2, tiled[1]);
		assertEquals(1, tiled[2]);
		assertEquals(2, tiled[3]);
		assertEquals(1, tiled[4]);
		assertEquals(3, tiled[5]);
		assertEquals(4, tiled[6]);
		assertEquals(3, tiled[7]);
	}

	@Test
	void frameKeepsCornersTransparentCenterAndStretchesEdges() {
		int[] source = {
			10, 20, 30,
			40, 50, 60,
			70, 80, 90
		}; // 3x3, slice 1
		int[] framed = BackdropImages.frame(source, 3, 3, 1, 5, 5);

		assertEquals(25, framed.length);
		assertEquals(10, framed[0]);
		assertEquals(30, framed[4]);
		assertEquals(70, framed[20]);
		assertEquals(90, framed[24]);
		// stretched top edge comes from source (1,0)
		assertEquals(20, framed[2]);
		// stretched left edge comes from source (0,1)
		assertEquals(40, framed[10]);
		// center stays transparent
		assertEquals(0, framed[12]);
		assertArrayEquals(new int[]{0, 0, 0, 0, 0}, new int[]{framed[6], framed[7], framed[8], framed[11], framed[13]});
	}
}
