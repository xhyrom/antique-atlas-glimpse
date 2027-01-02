package dev.xhyrom.glimpse.core;

public final class MarkerPolicy {
	private MarkerPolicy() {
	}

	public static boolean structureVisible(double screenX, double screenY, double innerX, double innerY,
										   double innerWidth, double innerHeight, double inset) {
		return screenX >= innerX + inset && screenX <= innerX + innerWidth - inset
			&& screenY >= innerY + inset && screenY <= innerY + innerHeight - inset;
	}

	public static boolean waypointClamped(double screenX, double screenY, double innerX, double innerY,
										  double innerWidth, double innerHeight, double inset) {
		return screenX < innerX + inset || screenX > innerX + innerWidth - inset
			|| screenY < innerY + inset || screenY > innerY + innerHeight - inset;
	}
}
