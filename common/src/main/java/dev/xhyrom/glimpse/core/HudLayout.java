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

	/**
	 * Distance from the screen top to the frame, keeping it below vanilla's
	 * status effect icons (24 px, beneficial row at y=1, harmful row at y=27).
	 */
	public static int topOffset(int margin, boolean beneficialIcons, boolean harmfulIcons) {
		int iconsBottom = harmfulIcons ? 51 : beneficialIcons ? 25 : 0;
		return iconsBottom == 0 ? margin : Math.max(margin, iconsBottom + 2);
	}

	public static HudLayout compute(int screenWidth, int mapSize, int margin, int frameBorder, int top) {
		int outerSize = mapSize + frameBorder * 2;
		Rect outer = new Rect(screenWidth - margin - outerSize, top, outerSize, outerSize);
		Rect inner = new Rect(outer.x() + frameBorder, outer.y() + frameBorder, mapSize, mapSize);
		return new HudLayout(outer, inner, inner.x() + mapSize / 2, inner.y() + mapSize / 2);
	}

	public int mapSize() {
		return inner.width();
	}
}
