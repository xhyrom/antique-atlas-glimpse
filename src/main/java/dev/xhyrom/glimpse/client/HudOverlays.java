package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.HudMath;
import dev.xhyrom.glimpse.core.ThrottledCache;
import folk.sisby.antique_atlas.AntiqueAtlas;
import folk.sisby.antique_atlas.MarkerTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import folk.sisby.antique_atlas.util.ColorUtil;
import folk.sisby.surveyor.PlayerSummary;
import folk.sisby.surveyor.client.SurveyorClient;
import folk.sisby.surveyor.landmark.Landmark;
import folk.sisby.surveyor.landmark.component.LandmarkComponentTypes;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Markers and other players drawn over whichever map layer is active, so
 * waypoints and friends stay visible on the surface and cave layers alike.
 */
final class HudOverlays {
	private static final double MARKER_INSET = 8.0;
	private static final double FRIEND_INSET = 4.0;
	private static final float MARKER_SCALE = 0.5F;
	private static final float FRIEND_SCALE = 0.85F;
	private static final float CLAMPED_ALPHA = 0.65F;
	private static final int FRIEND_TINT = 0xFFB8D8FF;
	private static final int FRIEND_TINT_CLAMPED = 0xBFB8D8FF;
	private static final long MARKER_REFRESH_NANOS = 500_000_000L;
	private static final ThrottledCache<MarkerSnapshot> MARKER_CACHE = new ThrottledCache<>(MARKER_REFRESH_NANOS);

	private HudOverlays() {
	}

	private record MarkerEntry(double x, double z, MarkerTexture texture, float[] accent) {
	}

	private record MarkerSnapshot(WorldAtlasData atlas, boolean includeStructureMarkers, MarkerEntry[] entries) {
	}

	static void drawMarkers(HudLayerRenderContext context, boolean includeStructureMarkers) {
		WorldAtlasData atlas = context.layerContext().atlasData();
		if (atlas == null) return;

		HudViewport viewport = context.viewport();
		long now = System.nanoTime();
		MarkerSnapshot snapshot = MARKER_CACHE.get(now, () -> buildMarkerSnapshot(atlas, includeStructureMarkers));
		if (snapshot.atlas() != atlas || snapshot.includeStructureMarkers() != includeStructureMarkers) {
			MARKER_CACHE.invalidate();
			snapshot = MARKER_CACHE.get(now, () -> buildMarkerSnapshot(atlas, includeStructureMarkers));
		}
		for (MarkerEntry entry : snapshot.entries()) {
			HudMath.Point point = context.map().project(entry.x(), entry.z());
			HudMath.ClampResult clamp = HudMath.clamp(
				point,
				viewport.innerX() + MARKER_INSET,
				viewport.innerY() + MARKER_INSET,
				viewport.innerRight() - MARKER_INSET,
				viewport.innerBottom() - MARKER_INSET
			);
			float alpha = clamp.clamped() ? CLAMPED_ALPHA : 1.0F;
			entry.texture().draw(
				context.drawContext().getMatrices(), null,
				clamp.point().x(), clamp.point().y(), 0.0F,
				MARKER_SCALE, 1, entry.accent(), 1.0F, alpha, AtlasRenderer.MAX_LIGHT
			);
		}
	}

	private static MarkerSnapshot buildMarkerSnapshot(WorldAtlasData atlas, boolean includeStructureMarkers) {
		Map<Landmark, MarkerTexture> markers = includeStructureMarkers ? atlas.getAllMarkers(1) : atlas.getEditableLandmarks();
		List<MarkerEntry> entries = new ArrayList<>(markers.size());
		for (Map.Entry<Landmark, MarkerTexture> entry : markers.entrySet()) {
			Landmark landmark = entry.getKey();
			BlockPos pos = landmark.get(LandmarkComponentTypes.POS);
			if (pos == null) continue;
			MarkerTexture texture = entry.getValue() == null ? MarkerTexture.DEFAULT : entry.getValue();
			Integer color = landmark.get(LandmarkComponentTypes.COLOR);
			float[] accent = color == null ? null : ColorUtil.componentsFromRgb(color);
			entries.add(new MarkerEntry(pos.getX() + 0.5, pos.getZ() + 0.5, texture, accent));
		}
		return new MarkerSnapshot(atlas, includeStructureMarkers, entries.toArray(MarkerEntry[]::new));
	}

	static void drawFriends(HudLayerRenderContext context) {
		ClientWorld world = context.layerContext().world();
		ClientPlayerEntity self = context.layerContext().player();
		if (world == null || self == null) return;

		UUID selfUuid = SurveyorClient.getClientUuid();
		HudViewport viewport = context.viewport();
		for (Map.Entry<UUID, PlayerSummary> entry : AntiqueAtlas.getOrderedFriends().entrySet()) {
			UUID uuid = entry.getKey();
			PlayerSummary friend = entry.getValue();
			if (!FriendFilter.isShown(uuid, selfUuid, friend, world.getRegistryKey())) continue;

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
