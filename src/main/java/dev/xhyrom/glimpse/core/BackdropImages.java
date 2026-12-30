package dev.xhyrom.glimpse.core;

/**
 * Pure pixel composition for the cached HUD backdrop and frame textures.
 * Pixel values are treated as opaque ARGB ints.
 */
public final class BackdropImages {
	private BackdropImages() {
	}

	public static int[] tile(int[] source, int srcW, int srcH, int dstW, int dstH) {
		int[] out = new int[dstW * dstH];
		for (int y = 0; y < dstH; y++) {
			int sy = y % srcH;
			int row = sy * srcW;
			int dstRow = y * dstW;
			for (int x = 0; x < dstW; x++) {
				out[dstRow + x] = source[row + (x % srcW)];
			}
		}
		return out;
	}

	/**
	 * Composes a nine-slice frame into a destination-sized image. Corners keep
	 * their source pixels, edges are stretched from the source middle band and
	 * the center stays fully transparent.
	 */
	public static int[] frame(int[] source, int srcW, int srcH, int slice, int dstW, int dstH) {
		int[] out = new int[dstW * dstH];
		if (dstW <= 0 || dstH <= 0) return out;
		int s = Math.max(0, Math.min(slice, Math.min(dstW / 2, dstH / 2)));
		for (int y = 0; y < dstH; y++) {
			int sy = stretchCoord(y, dstH, srcH, s);
			int dstRow = y * dstW;
			for (int x = 0; x < dstW; x++) {
				if (x >= s && x < dstW - s && y >= s && y < dstH - s) continue;
				int sx = stretchCoord(x, dstW, srcW, s);
				out[dstRow + x] = source[sy * srcW + sx];
			}
		}
		return out;
	}

	private static int stretchCoord(int dst, int dstSize, int srcSize, int slice) {
		int srcSlice = Math.min(slice, srcSize / 2);
		if (dst < slice) {
			return srcSlice == 0 ? 0 : dst * srcSlice / slice;
		}
		if (dst >= dstSize - slice) {
			int fromEnd = dstSize - 1 - dst;
			int srcEndStart = srcSize - srcSlice;
			return srcSlice == 0 ? srcSize - 1 : srcEndStart + fromEnd * srcSlice / slice;
		}
		int dstSpan = dstSize - 2 * slice;
		int srcSpan = Math.max(1, srcSize - 2 * srcSlice);
		int offset = (int) Math.floor((dst - slice) * (double) srcSpan / Math.max(1, dstSpan));
		offset = Math.max(0, Math.min(srcSpan - 1, offset));
		return srcSlice + offset;
	}
}
