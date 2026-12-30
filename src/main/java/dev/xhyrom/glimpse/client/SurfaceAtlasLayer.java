package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.api.HudLayer;
import dev.xhyrom.glimpse.api.HudLayerContext;
import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import folk.sisby.antique_atlas.util.DrawBatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * The default HUD layer: draws the explored Antique Atlas surface tiles around
 * the player. Markers and players are drawn by {@link HudOverlays}.
 */
public final class SurfaceAtlasLayer implements HudLayer {
	private static final int WHITE = 0xFFFFFFFF;
	private final SurfaceTileCache tileCache = new SurfaceTileCache();

	@Override
	public Identifier id() {
		return Glimpse.id("surface");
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
		int[] bounds = HudMath.visibleChunkBounds(viewport.playerX(), viewport.playerZ(), viewport.innerSize(), viewport.zoom());
		SurfaceTileCache.Batch[] batches = tileCache.get(atlas, bounds, System.nanoTime());
		if (batches.length == 0) return;

		MatrixStack matrices = context.drawContext().getMatrices();
		context.map().push(matrices);
		try {
			// The iterator's subtile grid starts at the scope's minimum chunk;
			// shift it to world pixel coordinates before the map transform.
			matrices.translate(
				bounds[0] * (double) GlimpseConstants.TILE_BLOCKS,
				bounds[1] * (double) GlimpseConstants.TILE_BLOCKS,
				0.0
			);
			int size = GlimpseConstants.SUBTILE_PIXELS;
			for (SurfaceTileCache.Batch batch : batches) {
				try (DrawBatcher batcher = new DrawBatcher(matrices, null, batch.texture(), 32, 48, AtlasRenderer.MAX_LIGHT, true)) {
					int[] xs = batch.xs();
					int[] ys = batch.ys();
					int[] us = batch.us();
					int[] vs = batch.vs();
					for (int i = 0; i < batch.count(); i++) {
						batcher.add(xs[i], ys[i], 0.0F, size, size, us[i], vs[i], size, size, WHITE);
					}
				}
			}
		} finally {
			context.map().pop(matrices);
		}
	}
}
