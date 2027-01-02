package dev.xhyrom.glimpse.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudMathTest {
	private static final double EPS = 1e-9;

	private static void assertPoint(double x, double y, HudMath.Point point) {
		assertEquals(x, point.x(), EPS);
		assertEquals(y, point.y(), EPS);
	}

	@Test
	void rotationMapsFacingDirectionToScreenUp() {
		// yaw: 0=south(+Z), 90=west(-X), 180=north(-Z), -90=east(+X)
		for (double yaw : new double[]{0, 90, 180, -90}) {
			double dx = -Math.sin(Math.toRadians(yaw)) * 10;
			double dz = Math.cos(Math.toRadians(yaw)) * 10;
			HudMath.Point p = HudMath.projectFromPlayer(dx, dz, 1.0, HudMath.rotationDegrees(yaw));
			assertEquals(0.0, p.x(), EPS);
			assertEquals(-10.0, p.y(), EPS);
		}
		assertEquals(-20.0, HudMath.projectFromPlayer(0, 10, 2.0, HudMath.rotationDegrees(0)).y(), EPS);
		assertEquals(10.0, HudMath.projectFromPlayer(10, 0, 1.0, HudMath.rotationDegrees(180)).x(), EPS);
	}

	@Test
	void rotationDegreesIsNormalized() {
		assertEquals(180.0, HudMath.rotationDegrees(0), EPS);
		assertEquals(0.0, HudMath.rotationDegrees(180), EPS);
		assertEquals(90.0, HudMath.rotationDegrees(450), EPS);
		assertEquals(270.0, HudMath.rotationDegrees(-90), EPS);
	}

	@Test
	void compassFollowsRotation() {
		double north = HudMath.rotationDegrees(180);
		assertPoint(0, -1, HudMath.compassUnit(0, north));
		assertPoint(1, 0, HudMath.compassUnit(1, north));
		assertPoint(0, 1, HudMath.compassUnit(2, north));
		assertPoint(-1, 0, HudMath.compassUnit(3, north));

		double south = HudMath.rotationDegrees(0);
		assertPoint(0, -1, HudMath.compassUnit(2, south));
		assertPoint(-1, 0, HudMath.compassUnit(1, south));
		assertPoint(1, 0, HudMath.compassUnit(3, south));

		double west = HudMath.rotationDegrees(90);
		assertPoint(0, -1, HudMath.compassUnit(3, west));
		assertPoint(1, 0, HudMath.compassUnit(0, west));
	}

	@Test
	void arrowRotationMatchesAntiqueAtlas() {
		assertEquals(0.0, HudMath.playerArrowRotation(123, true), EPS);
		assertEquals(180.0, HudMath.playerArrowRotation(0, false), EPS);
		assertEquals(0.0, HudMath.playerArrowRotation(180, false), EPS);
		assertEquals(270.0, HudMath.playerArrowRotation(90, false), EPS);
		assertEquals(90.0, HudMath.playerArrowRotation(-90, false), EPS);
		assertEquals(202.5, HudMath.playerArrowRotation(20, false), EPS);
	}

	@Test
	void clampReportsClampedAndKeepsInsideUntouched() {
		HudMath.ClampResult inside = HudMath.clamp(new HudMath.Point(10, -10), -40, -40, 40, 40);
		assertFalse(inside.clamped());
		assertPoint(10, -10, inside.point());

		HudMath.ClampResult edge = HudMath.clamp(new HudMath.Point(100, -100), -40, -40, 40, 40);
		assertTrue(edge.clamped());
		assertPoint(40, -40, edge.point());
	}

	@Test
	void visibleChunkBoundsCoverRotatedCorners() {
		assertArrayEquals(new int[]{-6, -6, 5, 5}, HudMath.visibleChunkBounds(0.5, 0.5, 96, 1.0));

		double playerX = 1000.25;
		double playerZ = -2000.75;
		for (double size : new double[]{48, 96, 192}) {
			for (double zoom : new double[]{0.5, 1.0, 3.0}) {
				int[] bounds = HudMath.visibleChunkBounds(playerX, playerZ, size, zoom);
				double half = size / 2.0;
				for (double angle : new double[]{0, 45, 123, 180, 270}) {
					double cos = Math.cos(Math.toRadians(angle));
					double sin = Math.sin(Math.toRadians(angle));
					for (double cx : new double[]{-half, half}) {
						for (double cy : new double[]{-half, half}) {
							double worldX = playerX + (cx * cos - cy * sin) / zoom;
							double worldZ = playerZ + (cx * sin + cy * cos) / zoom;
							int chunkX = (int) Math.floor(worldX / 16.0);
							int chunkZ = (int) Math.floor(worldZ / 16.0);
							assertTrue(chunkX >= bounds[0] && chunkX <= bounds[2], "chunkX out of bounds");
							assertTrue(chunkZ >= bounds[1] && chunkZ <= bounds[3], "chunkZ out of bounds");
						}
					}
				}
				double marginEdge = playerX - (size / 2.0) * Math.sqrt(2) / zoom - 15.9;
				assertTrue(bounds[0] <= (int) Math.floor(marginEdge / 16.0), "missing one-chunk margin");
			}
		}
	}

	@Test
	void zoomAndSizeClamp() {
		assertEquals(0.5, HudMath.clampZoom(0.1), EPS);
		assertEquals(3.0, HudMath.clampZoom(9), EPS);
		assertEquals(1.0, HudMath.clampZoom(Double.NaN), EPS);
		assertEquals(1.25, HudMath.zoomIn(1.0), EPS);
		assertEquals(3.0, HudMath.zoomIn(3.0), EPS);
		assertEquals(0.8, HudMath.zoomOut(1.0), EPS);
		assertEquals(0.5, HudMath.zoomOut(0.5), EPS);
		assertEquals(48, HudMath.clampMapSize(10));
		assertEquals(192, HudMath.clampMapSize(999));
		assertEquals(0, HudMath.clampMargin(-5));
		assertEquals(64, HudMath.clampMargin(999));
	}
	@Test
	void rotationAwareBoundsAreTightForNorthUp() {
		assertArrayEquals(new int[]{-4, -4, 4, 4}, HudMath.visibleChunkBounds(0.5, 0.5, 96, 1.0, 0.0));
	}

	@Test
	void rotationAwareBoundsCoverRotatedCorners() {
		double playerX = 1000.25;
		double playerZ = -2000.75;
		for (double size : new double[]{48, 96, 192}) {
			for (double zoom : new double[]{0.5, 1.0, 3.0}) {
				for (double angle : new double[]{0, 37, 45, 123, 180, 270}) {
					int[] bounds = HudMath.visibleChunkBounds(playerX, playerZ, size, zoom, angle);
					double half = size / 2.0;
					double cos = Math.cos(Math.toRadians(angle));
					double sin = Math.sin(Math.toRadians(angle));
					for (double cx : new double[]{-half, half}) {
						for (double cy : new double[]{-half, half}) {
							double worldX = playerX + (cx * cos - cy * sin) / zoom;
							double worldZ = playerZ + (cx * sin + cy * cos) / zoom;
							int chunkX = (int) Math.floor(worldX / 16.0);
							int chunkZ = (int) Math.floor(worldZ / 16.0);
							assertTrue(chunkX >= bounds[0] && chunkX <= bounds[2], "chunkX out of bounds");
							assertTrue(chunkZ >= bounds[1] && chunkZ <= bounds[3], "chunkZ out of bounds");
						}
					}
				}
			}
		}
	}

}
