package dev.xhyrom.glimpse.core;

public final class HudTextCache {
	public interface Measurer {
		int width(String text);

		String trim(String text, int maxWidth);
	}

	private int coordX;
	private int coordY;
	private int coordZ;
	private String coordText = "";
	private int coordWidth;
	private boolean coordValid;

	private Object badgeKey;
	private int badgeMapSize = -1;
	private String badgeRaw = "";
	private String badgeText = "";
	private int badgeWidth;
	private boolean badgeValid;

	public String coordinates(int x, int y, int z, Measurer measurer) {
		if (!coordValid || coordX != x || coordY != y || coordZ != z) {
			coordX = x;
			coordY = y;
			coordZ = z;
			coordText = x + ", " + y + ", " + z;
			coordWidth = measurer.width(coordText);
			coordValid = true;
		}
		return coordText;
	}

	public int coordinateWidth() {
		return coordWidth;
	}

	public void clear() {
		coordValid = false;
		badgeValid = false;
	}

	public String badge(Object key, int mapSize, String rawText, Measurer measurer) {
		if (!badgeValid || badgeKey != key || badgeMapSize != mapSize || !badgeRaw.equals(rawText)) {
			badgeKey = key;
			badgeMapSize = mapSize;
			badgeRaw = rawText;
			badgeText = measurer.trim(rawText, Math.max(0, mapSize - 14));
			badgeWidth = measurer.width(badgeText);
			badgeValid = true;
		}
		return badgeText;
	}

	public int badgeWidth() {
		return badgeWidth;
	}
}
