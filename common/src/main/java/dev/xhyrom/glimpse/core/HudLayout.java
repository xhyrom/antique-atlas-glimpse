package dev.xhyrom.glimpse.core;

public record HudLayout(Rect outer, Rect inner, int centerX, int centerY) {
	public record Rect(int x, int y, int width, int height) {
		public int right() {
			return x + width;
		}

		public int bottom() {
			return y + height;
		}
	}

	public static HudLayout compute(int screenWidth, int mapSize, int margin, int frameBorder) {
		int outerSize = mapSize + frameBorder * 2;
		Rect outer = new Rect(screenWidth - margin - outerSize, margin, outerSize, outerSize);
		Rect inner = new Rect(outer.x() + frameBorder, outer.y() + frameBorder, mapSize, mapSize);
		return new HudLayout(outer, inner, inner.x() + mapSize / 2, inner.y() + mapSize / 2);
	}

	public int mapSize() {
		return inner.width();
	}
}
