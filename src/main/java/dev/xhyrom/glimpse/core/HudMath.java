package dev.xhyrom.glimpse.core;

public final class HudMath {
	private static final double[] COMPASS_X = {0.0, 1.0, 0.0, -1.0};
	private static final double[] COMPASS_Y = {-1.0, 0.0, 1.0, 0.0};

	private HudMath() {
	}

	public record Point(double x, double y) {
	}

	public record ClampResult(Point point, boolean clamped) {
	}

	public static double rotationDegrees(double yaw) {
		return normalizeDegrees(180.0 - yaw);
	}

	public static Point rotate(double x, double y, double degrees) {
		double radians = Math.toRadians(degrees);
		double cos = Math.cos(radians);
		double sin = Math.sin(radians);
		return new Point(x * cos - y * sin, x * sin + y * cos);
	}

	public static Point projectFromPlayer(double dx, double dz, double zoom, double rotationDegrees) {
		return rotate(dx * zoom, dz * zoom, rotationDegrees);
	}

	public static double playerArrowRotation(double yaw, boolean rotating) {
		if (rotating) return 0.0;
		double snapped = Math.round(yaw / 360.0 * 16.0) / 16.0 * 360.0;
		return normalizeDegrees(180.0 + snapped);
	}

	public static Point compassUnit(int index, double rotationDegrees) {
		if (index < 0 || index >= COMPASS_X.length) {
			throw new IllegalArgumentException("Compass index must be 0..3");
		}
		return rotate(COMPASS_X[index], COMPASS_Y[index], rotationDegrees);
	}

	public static ClampResult clamp(Point point, double minX, double minY, double maxX, double maxY) {
		double x = Math.max(minX, Math.min(maxX, point.x()));
		double y = Math.max(minY, Math.min(maxY, point.y()));
		boolean clamped = x != point.x() || y != point.y();
		return new ClampResult(new Point(x, y), clamped);
	}

	public static int[] visibleChunkBounds(double playerX, double playerZ, double mapSize, double zoom) {
		double radius = (mapSize / 2.0) * Math.sqrt(2.0) / zoom + GlimpseConstants.TILE_BLOCKS;
		int minChunkX = (int) Math.floor((playerX - radius) / GlimpseConstants.TILE_BLOCKS);
		int minChunkZ = (int) Math.floor((playerZ - radius) / GlimpseConstants.TILE_BLOCKS);
		int maxChunkX = (int) Math.floor((playerX + radius) / GlimpseConstants.TILE_BLOCKS);
		int maxChunkZ = (int) Math.floor((playerZ + radius) / GlimpseConstants.TILE_BLOCKS);
		return new int[]{minChunkX, minChunkZ, maxChunkX, maxChunkZ};
	}

	public static int[] visibleChunkBounds(double playerX, double playerZ, double mapSize, double zoom, double rotationDegrees) {
		double radians = Math.toRadians(rotationDegrees);
		double extent = Math.abs(Math.cos(radians)) + Math.abs(Math.sin(radians));
		double radius = (mapSize / 2.0) * extent / zoom + GlimpseConstants.TILE_BLOCKS;
		int minChunkX = (int) Math.floor((playerX - radius) / GlimpseConstants.TILE_BLOCKS);
		int minChunkZ = (int) Math.floor((playerZ - radius) / GlimpseConstants.TILE_BLOCKS);
		int maxChunkX = (int) Math.floor((playerX + radius) / GlimpseConstants.TILE_BLOCKS);
		int maxChunkZ = (int) Math.floor((playerZ + radius) / GlimpseConstants.TILE_BLOCKS);
		return new int[]{minChunkX, minChunkZ, maxChunkX, maxChunkZ};
	}

	public static double clampZoom(double zoom) {
		if (Double.isNaN(zoom)) return GlimpseConstants.DEFAULT_ZOOM;
		return Math.max(GlimpseConstants.MIN_ZOOM, Math.min(GlimpseConstants.MAX_ZOOM, zoom));
	}

	public static double zoomIn(double zoom) {
		return clampZoom(clampZoom(zoom) * GlimpseConstants.ZOOM_STEP);
	}

	public static double zoomOut(double zoom) {
		return clampZoom(clampZoom(zoom) / GlimpseConstants.ZOOM_STEP);
	}

	public static int clampMapSize(int size) {
		return Math.max(GlimpseConstants.MIN_MAP_SIZE, Math.min(GlimpseConstants.MAX_MAP_SIZE, size));
	}

	public static int clampMargin(int margin) {
		return Math.max(GlimpseConstants.MIN_MARGIN, Math.min(GlimpseConstants.MAX_MARGIN, margin));
	}

	private static double normalizeDegrees(double degrees) {
		double normalized = degrees % 360.0;
		if (normalized < 0.0) normalized += 360.0;
		return normalized == 360.0 ? 0.0 : normalized;
	}
}
