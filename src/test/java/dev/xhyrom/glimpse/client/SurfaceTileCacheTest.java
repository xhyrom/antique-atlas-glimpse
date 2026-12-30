package dev.xhyrom.glimpse.client;

import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.tiles.SubTile;
import folk.sisby.antique_atlas.gui.tiles.SubTileQuartet;
import folk.sisby.antique_atlas.gui.tiles.TileRenderIterator;
import folk.sisby.antique_atlas.util.Rect;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurfaceTileCacheTest {
	@TempDir
	static Path tempDir;

	private static TileTexture GRASS;
	private static TileTexture WATER;

	@BeforeAll
	static void initConfigDir() throws Exception {
		Field gameDir = FabricLoaderImpl.class.getDeclaredField("gameDir");
		gameDir.setAccessible(true);
		gameDir.set(FabricLoaderImpl.INSTANCE, tempDir);
		Field configDir = FabricLoaderImpl.class.getDeclaredField("configDir");
		configDir.setAccessible(true);
		configDir.set(FabricLoaderImpl.INSTANCE, tempDir.resolve("config"));
		GRASS = TileTexture.empty(Identifier.of("glimpse_test", "grass"), false);
		WATER = TileTexture.empty(Identifier.of("glimpse_test", "water"), false);
	}

	private static final class TestAtlas extends WorldAtlasData {
		void put(int x, int z, TileTexture texture) {
			biomeTiles.put(new ChunkPos(x, z), texture);
		}
	}

	private static WorldAtlasData atlas() {
		TestAtlas atlas = new TestAtlas();
		for (int x = -4; x <= 6; x++) {
			for (int z = -4; z <= 6; z++) {
				TileTexture texture = ((x + z) & 1) == 0 ? GRASS : WATER;
				atlas.put(x, z, texture);
			}
		}
		return atlas;
	}

	@Test
	void builtQuadsMatchTileRenderIteratorSubtiles() {
		WorldAtlasData atlas = atlas();
		int[] bounds = {0, 0, 1, 1};
		SurfaceTileCache.Batch[] batches = SurfaceTileCache.build(atlas, bounds);

		TileRenderIterator iterator = new TileRenderIterator(atlas);
		iterator.setStep(1);
		iterator.setScope(new Rect(bounds[0], bounds[1], bounds[2], bounds[3]));
		int expectedQuads = 0;
		java.util.Map<Identifier, Integer> expectedByTexture = new java.util.HashMap<>();
		for (SubTileQuartet quartet : iterator) {
			for (SubTile subtile : quartet) {
				if (subtile == null || subtile.texture == null) continue;
				expectedQuads++;
				expectedByTexture.merge(subtile.texture.id(), 1, Integer::sum);
			}
		}

		int actualQuads = 0;
		java.util.Map<Identifier, Integer> actualByTexture = new java.util.HashMap<>();
		for (SurfaceTileCache.Batch batch : batches) {
			actualQuads += batch.count();
			actualByTexture.put(batch.texture(), batch.count());
		}
		assertEquals(expectedQuads, actualQuads);
		assertEquals(expectedByTexture, actualByTexture);
		assertTrue(expectedQuads > 0);
	}

	@Test
	void cacheReusesBatchesUntilBoundsOrTtlChange() {
		WorldAtlasData atlas = atlas();
		SurfaceTileCache cache = new SurfaceTileCache();

		SurfaceTileCache.Batch[] first = cache.get(atlas, new int[]{0, 0, 1, 1}, 1_000_000_000L);
		SurfaceTileCache.Batch[] same = cache.get(atlas, new int[]{0, 0, 1, 1}, 1_500_000_000L);
		assertSame(first, same);

		SurfaceTileCache.Batch[] moved = cache.get(atlas, new int[]{1, 1, 2, 2}, 1_600_000_000L);
		assertNotSame(first, moved);

		SurfaceTileCache.Batch[] expired = cache.get(atlas, new int[]{1, 1, 2, 2}, 1_600_000_000L + SurfaceTileCache.REFRESH_NANOS);
		assertNotSame(moved, expired);
	}
}
