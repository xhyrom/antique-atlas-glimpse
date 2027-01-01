package dev.xhyrom.glimpse.client;

import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.tiles.SubTile;
import folk.sisby.antique_atlas.gui.tiles.SubTileQuartet;
import folk.sisby.antique_atlas.gui.tiles.TileRenderIterator;
import folk.sisby.antique_atlas.util.Rect;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurfaceTileCacheTest {
	@TempDir
	static Path tempDir;

	private static TileTexture GRASS;
	private static TileTexture WATER;
	private static TileTexture GRASS_DUPLICATE;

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
		GRASS_DUPLICATE = TileTexture.empty(Identifier.of("glimpse_test", "grass"), false);
	}

	private static final class TestAtlas extends WorldAtlasData {
		void put(int x, int z, TileTexture texture) {
			biomeTiles.put(new ChunkPos(x, z), texture);
		}
	}

	private static TestAtlas atlas() {
		TestAtlas atlas = new TestAtlas();
		for (int x = -4; x <= 6; x++) {
			for (int z = -4; z <= 6; z++) {
				TileTexture texture = ((x + z) & 1) == 0 ? GRASS : WATER;
				atlas.put(x, z, texture);
			}
		}
		return atlas;
	}

	private static final class StubVersions implements SurfaceTileCache.TileVersionSource {
		final Long2IntOpenHashMap chunks = new Long2IntOpenHashMap();
		int structure;

		@Override
		public int chunkVersion(WorldAtlasData atlas, long chunkKey) {
			return chunks.getOrDefault(chunkKey, 0);
		}

		@Override
		public int structureVersion(WorldAtlasData atlas) {
			return structure;
		}
	}

	private static final int PIXEL = 8;

	@Test
	void builtQuadsMatchTileRenderIteratorSubtilesWithoutOverscan() {
		WorldAtlasData atlas = atlas();
		int[] bounds = {0, 0, 1, 1};
		SurfaceTileCache.Batch[] batches = SurfaceTileCache.build(atlas, bounds);

		int widthBlocks = (bounds[2] - bounds[0] + 1) * 16;
		int heightBlocks = (bounds[3] - bounds[1] + 1) * 16;
		TileRenderIterator iterator = new TileRenderIterator(atlas);
		iterator.setStep(1);
		iterator.setScope(new Rect(bounds[0], bounds[1], bounds[2], bounds[3]));
		int expectedQuads = 0;
		Map<Identifier, Integer> expectedByTexture = new HashMap<>();
		for (SubTileQuartet quartet : iterator) {
			for (SubTile subtile : quartet) {
				if (subtile == null || subtile.texture == null) continue;
				int px = subtile.x * PIXEL;
				int py = subtile.y * PIXEL;
				if (px < 0 || py < 0 || px + PIXEL > widthBlocks || py + PIXEL > heightBlocks) continue;
				expectedQuads++;
				expectedByTexture.merge(subtile.texture.id(), 1, Integer::sum);
			}
		}

		int actualQuads = 0;
		Map<Identifier, Integer> actualByTexture = new HashMap<>();
		for (SurfaceTileCache.Batch batch : batches) {
			actualQuads += batch.count();
			actualByTexture.put(batch.texture(), batch.count());
			for (int i = 0; i < batch.count(); i++) {
				assertTrue(batch.xs()[i] >= 0 && batch.ys()[i] >= 0, "negative overscan quad");
				assertTrue(batch.xs()[i] + PIXEL <= widthBlocks, "right overscan quad");
				assertTrue(batch.ys()[i] + PIXEL <= heightBlocks, "bottom overscan quad");
			}
		}
		assertEquals(expectedQuads, actualQuads);
		assertEquals(expectedByTexture, actualByTexture);
		assertTrue(expectedQuads > 0);
	}

	@Test
	void reusesBatchesWhenVersionAndWindowUnchanged() {
		WorldAtlasData atlas = atlas();
		SurfaceTileCache cache = new SurfaceTileCache();
		StubVersions versions = new StubVersions();

		SurfaceTileCache.Batch[] first = cache.get(atlas, new int[]{0, 0, 1, 1}, 1_000_000_000L, versions);
		SurfaceTileCache.Batch[] same = cache.get(atlas, new int[]{0, 0, 1, 1}, 1_900_000_000L, versions);
		assertSame(first, same);
	}

	@Test
	void rebuildsWhenChunkVersionChanges() {
		WorldAtlasData atlas = atlas();
		SurfaceTileCache cache = new SurfaceTileCache();
		StubVersions versions = new StubVersions();

		SurfaceTileCache.Batch[] first = cache.get(atlas, new int[]{0, 0, 1, 1}, 0L, versions);
		versions.chunks.put(ChunkPos.toLong(0, 0), 1);
		SurfaceTileCache.Batch[] second = cache.get(atlas, new int[]{0, 0, 1, 1}, 10L, versions);
		assertNotSame(first, second);

		versions.structure = 1;
		SurfaceTileCache.Batch[] third = cache.get(atlas, new int[]{0, 0, 1, 1}, 20L, versions);
		assertNotSame(second, third);
	}

	@Test
	void hysteresisKeepsWindowWhenBoundsSlideInsideMargin() {
		WorldAtlasData atlas = atlas();
		SurfaceTileCache cache = new SurfaceTileCache();
		StubVersions versions = new StubVersions();

		SurfaceTileCache.Batch[] first = cache.get(atlas, new int[]{0, 0, 1, 1}, 0L, versions);
		SurfaceTileCache.Batch[] slid = cache.get(atlas, new int[]{1, 1, 2, 2}, 10L, versions);
		assertSame(first, slid);
	}

	@Test
	void groupsByTextureIdentifier() {
		TestAtlas atlas = new TestAtlas();
		for (int x = -2; x <= 3; x++) {
			for (int z = -2; z <= 3; z++) {
				atlas.put(x, z, ((x + z) & 1) == 0 ? GRASS : GRASS_DUPLICATE);
			}
		}
		SurfaceTileCache.Batch[] batches = SurfaceTileCache.build(atlas, new int[]{0, 0, 1, 1});
		assertEquals(1, batches.length);
		assertEquals(GRASS.id(), batches[0].texture());
		assertTrue(batches[0].count() > 0);
	}
	@Test
	void windowBoundsMatchBuiltScope() {
		WorldAtlasData atlas = atlas();
		SurfaceTileCache cache = new SurfaceTileCache();
		StubVersions versions = new StubVersions();
		cache.get(atlas, new int[]{0, 0, 1, 1}, 0L, versions);
		assertArrayEquals(new int[]{-1, -1, 2, 2}, cache.windowBounds());
	}

}
