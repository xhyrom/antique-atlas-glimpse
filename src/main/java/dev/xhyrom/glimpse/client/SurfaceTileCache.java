package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.core.GlimpseConstants;
import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.tiles.SubTile;
import folk.sisby.antique_atlas.gui.tiles.SubTileQuartet;
import folk.sisby.antique_atlas.gui.tiles.TileRenderIterator;
import folk.sisby.antique_atlas.util.Rect;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds flat, reusable quad batches for the visible surface tiles. The cache
 * is reused across frames while the chunk bounds and atlas stay the same and
 * is refreshed at most once per second to pick up newly surveyed tiles.
 */
final class SurfaceTileCache {
	static final long REFRESH_NANOS = 1_000_000_000L;

	record Batch(Identifier texture, int[] xs, int[] ys, int[] us, int[] vs, int count) {
	}

	private WorldAtlasData cachedAtlas;
	private int[] cachedBounds;
	private long builtAtNanos;
	private Batch[] batches = new Batch[0];

	Batch[] get(WorldAtlasData atlas, int[] bounds, long nowNanos) {
		if (cachedAtlas != atlas || cachedBounds == null || !Arrays.equals(cachedBounds, bounds)
			|| nowNanos - builtAtNanos >= REFRESH_NANOS) {
			batches = build(atlas, bounds);
			cachedAtlas = atlas;
			cachedBounds = bounds.clone();
			builtAtNanos = nowNanos;
		}
		return batches;
	}

	static Batch[] build(WorldAtlasData atlas, int[] bounds) {
		TileRenderIterator iterator = new TileRenderIterator(atlas);
		iterator.setStep(1);
		iterator.setScope(new Rect(bounds[0], bounds[1], bounds[2], bounds[3]));

		Map<TileTexture, Grower> grouped = new IdentityHashMap<>();
		int pixelSize = GlimpseConstants.SUBTILE_PIXELS;
		for (SubTileQuartet quartet : iterator) {
			for (SubTile subtile : quartet) {
				if (subtile == null || subtile.texture == null) continue;
				Grower grower = grouped.computeIfAbsent(subtile.texture, ignored -> new Grower());
				grower.add(
					subtile.x * pixelSize,
					subtile.y * pixelSize,
					subtile.getTextureU() * pixelSize,
					subtile.getTextureV() * pixelSize
				);
			}
		}
		List<Batch> result = new ArrayList<>(grouped.size());
		for (Map.Entry<TileTexture, Grower> entry : grouped.entrySet()) {
			Grower grower = entry.getValue();
			result.add(new Batch(
				entry.getKey().id(),
				Arrays.copyOf(grower.xs, grower.count),
				Arrays.copyOf(grower.ys, grower.count),
				Arrays.copyOf(grower.us, grower.count),
				Arrays.copyOf(grower.vs, grower.count),
				grower.count
			));
		}
		return result.toArray(Batch[]::new);
	}

	private static final class Grower {
		int[] xs = new int[128];
		int[] ys = new int[128];
		int[] us = new int[128];
		int[] vs = new int[128];
		int count;

		void add(int x, int y, int u, int v) {
			if (count == xs.length) {
				int next = xs.length * 2;
				xs = Arrays.copyOf(xs, next);
				ys = Arrays.copyOf(ys, next);
				us = Arrays.copyOf(us, next);
				vs = Arrays.copyOf(vs, next);
			}
			xs[count] = x;
			ys[count] = y;
			us[count] = u;
			vs[count] = v;
			count++;
		}
	}
}
