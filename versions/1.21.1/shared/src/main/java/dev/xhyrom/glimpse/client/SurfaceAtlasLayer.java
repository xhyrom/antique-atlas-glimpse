package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.api.HudLayer;
import dev.xhyrom.glimpse.api.HudLayerContext;
import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.antique_atlas.AntiqueAtlas;
import folk.sisby.antique_atlas.MarkerTexture;
import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import folk.sisby.antique_atlas.gui.tiles.SubTile;
import folk.sisby.antique_atlas.gui.tiles.SubTileQuartet;
import folk.sisby.antique_atlas.gui.tiles.TileRenderIterator;
import folk.sisby.antique_atlas.util.ColorUtil;
import folk.sisby.antique_atlas.util.DrawBatcher;
import folk.sisby.antique_atlas.util.Rect;
import folk.sisby.surveyor.PlayerSummary;
import folk.sisby.surveyor.client.SurveyorClient;
import folk.sisby.surveyor.landmark.Landmark;
import folk.sisby.surveyor.landmark.component.LandmarkComponentTypes;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The default HUD layer: draws the explored Antique Atlas surface map around
 * the player, plus waypoint/structure markers and other online players.
 */
public final class SurfaceAtlasLayer implements HudLayer {
	private static final double MARKER_INSET = 8.0;
	private static final double FRIEND_INSET = 4.0;
	private static final float MARKER_SCALE = 0.5F;
	private static final float FRIEND_SCALE = 0.85F;
	private static final float CLAMPED_ALPHA = 0.65F;
	private static final int FRIEND_TINT = 0xFFB8D8FF;
	private static final int FRIEND_TINT_CLAMPED = 0xBFB8D8FF;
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
		drawTiles(context);
		GlimpseConfig config = GlimpseConfig.INSTANCE;
		if (config.showMarkers) drawMarkers(context);
		if (config.showPlayers) drawFriends(context);
	}

	private static void drawTiles(HudLayerRenderContext context) {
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

	private static void drawMarkers(HudLayerRenderContext context) {
		WorldAtlasData atlas = context.layerContext().atlasData();
		if (atlas == null) return;

		HudViewport viewport = context.viewport();
		for (Map.Entry<Landmark, MarkerTexture> entry : atlas.getAllMarkers(1).entrySet()) {
			Landmark landmark = entry.getKey();
			BlockPos pos = landmark.get(LandmarkComponentTypes.POS);
			if (pos == null) continue;

			MarkerTexture texture = entry.getValue() == null ? MarkerTexture.DEFAULT : entry.getValue();
			HudMath.Point point = context.map().project(pos.getX() + 0.5, pos.getZ() + 0.5);
			HudMath.ClampResult clamp = HudMath.clamp(
				point,
				viewport.innerX() + MARKER_INSET,
				viewport.innerY() + MARKER_INSET,
				viewport.innerRight() - MARKER_INSET,
				viewport.innerBottom() - MARKER_INSET
			);
			Integer color = landmark.get(LandmarkComponentTypes.COLOR);
			float[] accent = color == null ? null : ColorUtil.componentsFromRgb(color);
			float alpha = clamp.clamped() ? CLAMPED_ALPHA : 1.0F;
			texture.draw(
				context.drawContext().getMatrices(), null,
				clamp.point().x(), clamp.point().y(), 0.0F,
				MARKER_SCALE, 1, accent, 1.0F, alpha, AtlasRenderer.MAX_LIGHT
			);
		}
	}

	private static void drawFriends(HudLayerRenderContext context) {
		ClientWorld world = context.layerContext().world();
		ClientPlayerEntity self = context.layerContext().player();
		if (world == null || self == null) return;

		UUID selfUuid = SurveyorClient.getClientUuid();
		HudViewport viewport = context.viewport();
		for (Map.Entry<UUID, PlayerSummary> entry : AntiqueAtlas.getOrderedFriends().entrySet()) {
			UUID uuid = entry.getKey();
			if (uuid.equals(selfUuid)) continue;
			PlayerSummary friend = entry.getValue();
			if (friend == null || !friend.dimension().equals(world.getRegistryKey())) continue;

			HudMath.Point point = context.map().project(friend.pos().getX(), friend.pos().getZ());
			HudMath.ClampResult clamp = HudMath.clamp(
				point,
				viewport.innerX() + FRIEND_INSET,
				viewport.innerY() + FRIEND_INSET,
				viewport.innerRight() - FRIEND_INSET,
				viewport.innerBottom() - FRIEND_INSET
			);
			int argb = clamp.clamped() ? FRIEND_TINT_CLAMPED : FRIEND_TINT;
			HudChrome.drawPlayerIcon(context.drawContext(), clamp.point().x(), clamp.point().y(), 0.0, FRIEND_SCALE, argb);
		}
	}
}
