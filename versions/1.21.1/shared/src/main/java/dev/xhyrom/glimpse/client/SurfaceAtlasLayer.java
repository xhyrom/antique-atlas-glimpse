package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.api.HudLayer;
import dev.xhyrom.glimpse.api.HudLayerContext;
import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import folk.sisby.antique_atlas.gui.tiles.SubTile;
import folk.sisby.antique_atlas.gui.tiles.SubTileQuartet;
import folk.sisby.antique_atlas.gui.tiles.TileRenderIterator;
import folk.sisby.antique_atlas.util.DrawBatcher;
import folk.sisby.antique_atlas.util.Rect;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The default HUD layer: draws the explored Antique Atlas surface tiles around
 * the player. Markers and players are drawn by {@link HudOverlays}.
 */
public final class SurfaceAtlasLayer implements HudLayer {
	private static final int WHITE = 0xFFFFFFFF;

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
		TileRenderIterator iterator = new TileRenderIterator(atlas);
		iterator.setStep(1);
		iterator.setScope(new Rect(bounds[0], bounds[1], bounds[2], bounds[3]));

		Map<TileTexture, List<SubTile>> grouped = new IdentityHashMap<>();
		for (SubTileQuartet quartet : iterator) {
			for (SubTile subtile : quartet) {
				if (subtile == null || subtile.texture == null) continue;
				grouped.computeIfAbsent(subtile.texture, ignored -> new ArrayList<>()).add(subtile.copy());
			}
		}
		if (grouped.isEmpty()) return;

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
			for (Map.Entry<TileTexture, List<SubTile>> entry : grouped.entrySet()) {
				try (DrawBatcher batcher = new DrawBatcher(matrices, null, entry.getKey().id(), 32, 48, AtlasRenderer.MAX_LIGHT, true)) {
					for (SubTile subtile : entry.getValue()) {
						int drawX = subtile.x * GlimpseConstants.SUBTILE_PIXELS;
						int drawY = subtile.y * GlimpseConstants.SUBTILE_PIXELS;
						batcher.add(
							drawX, drawY, 0.0F,
							GlimpseConstants.SUBTILE_PIXELS, GlimpseConstants.SUBTILE_PIXELS,
							subtile.getTextureU() * GlimpseConstants.SUBTILE_PIXELS,
							subtile.getTextureV() * GlimpseConstants.SUBTILE_PIXELS,
							GlimpseConstants.SUBTILE_PIXELS, GlimpseConstants.SUBTILE_PIXELS,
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
