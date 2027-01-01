package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.core.GlimpseConstants;
import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.tiles.SubTile;
import folk.sisby.antique_atlas.gui.tiles.SubTileQuartet;
import folk.sisby.antique_atlas.gui.tiles.TileRenderIterator;
import folk.sisby.antique_atlas.util.Rect;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds flat, reusable quad batches for the visible surface tiles. A cached
 * window with one chunk of hysteresis is kept while the visible bounds stay
 * inside it and no chunk or structure tile version has changed.
 */
final class SurfaceTileCache {
	interface TileVersionSource {
		int chunkVersion(WorldAtlasData atlas, long chunkKey);

		int structureVersion(WorldAtlasData atlas);
	}

	record Batch(Identifier texture, int[] xs, int[] ys, int[] us, int[] vs, int count) {
	}

	private WorldAtlasData cachedAtlas;
	private int cachedStructureVersion = -1;
	private final int[] window = new int[4];
	private boolean windowValid;
	private final Long2IntOpenHashMap chunkVersions = new Long2IntOpenHashMap();
	private Batch[] batches = new Batch[0];

	int[] windowBounds() {
		if (!windowValid) return null;
		return new int[]{window[0], window[1], window[2], window[3]};
	}

	Batch[] get(WorldAtlasData atlas, int[] visibleBounds, long nowNanos, TileVersionSource versions) {
		if (atlas != cachedAtlas) {
			cachedAtlas = atlas;
			cachedStructureVersion = -1;
			windowValid = false;
			chunkVersions.clear();
		}
		int structureVersion = versions.structureVersion(atlas);
		if (structureVersion != cachedStructureVersion) {
			cachedStructureVersion = structureVersion;
			windowValid = false;
		}
		if (windowValid && containsWindow(visibleBounds) && !versionsChanged(atlas, versions)) {
			return batches;
		}
		if (!windowValid || !containsWindow(visibleBounds)) {
			window[0] = visibleBounds[0] - 1;
			window[1] = visibleBounds[1] - 1;
			window[2] = visibleBounds[2] + 1;
			window[3] = visibleBounds[3] + 1;
			windowValid = true;
			chunkVersions.clear();
		}
		rememberVersions(atlas, versions);
		batches = build(atlas, window);
		return batches;
	}

	private boolean containsWindow(int[] visibleBounds) {
		return visibleBounds[0] >= window[0] && visibleBounds[1] >= window[1]
			&& visibleBounds[2] <= window[2] && visibleBounds[3] <= window[3];
	}

	private boolean versionsChanged(WorldAtlasData atlas, TileVersionSource versions) {
		for (int x = window[0]; x <= window[2]; x++) {
			for (int z = window[1]; z <= window[3]; z++) {
				long key = net.minecraft.util.math.ChunkPos.toLong(x, z);
				if (versions.chunkVersion(atlas, key) != chunkVersions.getOrDefault(key, 0)) return true;
			}
		}
		return false;
	}

	private void rememberVersions(WorldAtlasData atlas, TileVersionSource versions) {
		chunkVersions.clear();
		for (int x = window[0]; x <= window[2]; x++) {
			for (int z = window[1]; z <= window[3]; z++) {
				long key = net.minecraft.util.math.ChunkPos.toLong(x, z);
				chunkVersions.put(key, versions.chunkVersion(atlas, key));
			}
		}
	}

	static Batch[] build(WorldAtlasData atlas, int[] bounds) {
		TileRenderIterator iterator = new TileRenderIterator(atlas);
		iterator.setStep(1);
		iterator.setScope(new Rect(bounds[0], bounds[1], bounds[2], bounds[3]));

		int pixelSize = GlimpseConstants.SUBTILE_PIXELS;
		int widthBlocks = (bounds[2] - bounds[0] + 1) * GlimpseConstants.TILE_BLOCKS;
		int heightBlocks = (bounds[3] - bounds[1] + 1) * GlimpseConstants.TILE_BLOCKS;
		Map<Identifier, Grower> grouped = new LinkedHashMap<>();
		for (SubTileQuartet quartet : iterator) {
			for (SubTile subtile : quartet) {
				if (subtile == null || subtile.texture == null) continue;
				int px = subtile.x * pixelSize;
				int py = subtile.y * pixelSize;
				if (px < 0 || py < 0 || px + pixelSize > widthBlocks || py + pixelSize > heightBlocks) continue;
				Identifier id = subtile.texture.id();
				Grower grower = grouped.computeIfAbsent(id, ignored -> new Grower());
				grower.add(
					px,
					py,
					subtile.getTextureU() * pixelSize,
					subtile.getTextureV() * pixelSize
				);
			}
		}
		List<Batch> result = new ArrayList<>(grouped.size());
		for (Map.Entry<Identifier, Grower> entry : grouped.entrySet()) {
			Grower grower = entry.getValue();
			result.add(new Batch(
				entry.getKey(),
				Arrays.copyOf(grower.xs, grower.count),
				Arrays.copyOf(grower.ys, grower.count),
				Arrays.copyOf(grower.us, grower.count),
				Arrays.copyOf(grower.vs, grower.count),
				grower.count
			));
		}
		result.sort(Comparator.comparing(batch -> batch.texture().toString()));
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
