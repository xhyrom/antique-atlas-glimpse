package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.api.HudLayer;
import dev.xhyrom.glimpse.api.HudLayerContext;
import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.api.WorldAtlasVersions;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.antique_atlas.WorldAtlasData;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * The default HUD layer: draws the explored Antique Atlas surface tiles around
 * the player. Markers and players are drawn by {@link HudOverlays}.
 */
public final class SurfaceAtlasLayer implements HudLayer {
	private static final Identifier ID = Glimpse.id("surface");
	private static final int WHITE = 0xFFFFFFFF;
	private static final SurfaceTileCache.TileVersionSource VERSIONS = new SurfaceTileCache.TileVersionSource() {
		@Override
		public int chunkVersion(WorldAtlasData atlas, long chunkKey) {
			return atlas instanceof WorldAtlasVersions versions ? versions.glimpse$chunkVersion(chunkKey)
				: (int) (System.nanoTime() / 1_000_000_000L);
		}

		@Override
		public int structureVersion(WorldAtlasData atlas) {
			return atlas instanceof WorldAtlasVersions versions ? versions.glimpse$structureVersion()
				: (int) (System.nanoTime() / 1_000_000_000L);
		}
	};

	private final SurfaceTileCache tileCache = new SurfaceTileCache();

	@Override
	public Identifier id() {
		return ID;
	}

	@Override
	public boolean isActive(HudLayerContext context) {
		return context.atlasData() != null && context.player() != null && context.world() != null;
	}

	@Override
	public void render(HudLayerRenderContext context) {
		WorldAtlasData atlas = context.layerContext().atlasData();
		if (atlas == null) return;

		HudViewport viewport = context.viewport();
		int[] bounds = HudMath.visibleChunkBounds(
			viewport.playerX(), viewport.playerZ(), viewport.innerSize(), viewport.zoom(), viewport.rotationDegrees()
		);
		SurfaceTileCache.Batch[] batches = tileCache.get(atlas, bounds, System.nanoTime(), VERSIONS);
		if (batches.length == 0) return;
		int[] window = tileCache.windowBounds();
		int originX = window != null ? window[0] : bounds[0];
		int originZ = window != null ? window[1] : bounds[1];

		MatrixStack matrices = context.drawContext().getMatrices();
		context.map().push(matrices);
		try {
			matrices.translate(
				originX * (double) GlimpseConstants.TILE_BLOCKS,
				originZ * (double) GlimpseConstants.TILE_BLOCKS,
				0.0
			);
			int size = GlimpseConstants.SUBTILE_PIXELS;
			try (GuiQuadBatcher batcher = new GuiQuadBatcher(matrices)) {
				for (SurfaceTileCache.Batch batch : batches) {
					int[] xs = batch.xs();
					int[] ys = batch.ys();
					int[] us = batch.us();
					int[] vs = batch.vs();
					for (int i = 0; i < batch.count(); i++) {
						batcher.quad(
							batch.texture(), 32, 48,
							xs[i], ys[i], 0.0, size, size,
							us[i], vs[i], size, size,
							WHITE
						);
					}
				}
			}
		} finally {
			context.map().pop(matrices);
		}
	}
}
