package dev.xhyrom.glimpse.api;

public record HudViewport(
	int innerX,
	int innerY,
	int innerSize,
	double centerX,
	double centerY,
	double playerX,
	double playerZ,
	double zoom,
	double rotationDegrees
) {
	public int innerRight() {
		return innerX + innerSize;
	}

	public int innerBottom() {
		return innerY + innerSize;
	}
}
