package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.api.WorldAtlasAccess;
import dev.xhyrom.glimpse.core.FriendSnapshotCache;
import dev.xhyrom.glimpse.core.MarkerPolicy;
import dev.xhyrom.glimpse.core.MarkerSnapshotCache;
import folk.sisby.antique_atlas.MarkerTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.antique_atlas.gui.AtlasRenderer;
import folk.sisby.surveyor.PlayerSummary;
import folk.sisby.surveyor.client.SurveyorClient;
import folk.sisby.surveyor.landmark.Landmark;
import folk.sisby.surveyor.landmark.component.LandmarkComponentTypes;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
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
	private static final MarkerSnapshotCache MARKER_CACHE = new MarkerSnapshotCache(MARKER_REFRESH_NANOS);
	private static final MarkerBuilder MARKER_BUILDER = new MarkerBuilder();
	private static final FriendSnapshotCache FRIEND_CACHE = new FriendSnapshotCache(500_000_000L);

	private HudOverlays() {
	}

	private static final class MarkerBuilder implements MarkerSnapshotCache.Builder {
		private WorldAtlasData atlas;
		private boolean includeStructure;

		void prepare(WorldAtlasData atlas, boolean includeStructure) {
			this.atlas = atlas;
			this.includeStructure = includeStructure;
		}

		@Override
		public void build(MarkerSnapshotCache.Snapshot snapshot) {
			buildMarkerSnapshot(atlas, includeStructure, snapshot);
		}
	}

	static void drawMarkers(HudLayerRenderContext context, boolean includeStructureMarkers) {
		WorldAtlasData atlas = context.layerContext().atlasData();
		if (atlas == null) return;

		HudViewport viewport = context.viewport();
		long now = System.nanoTime();
		MARKER_BUILDER.prepare(atlas, includeStructureMarkers);
		MarkerSnapshotCache.Snapshot snapshot = MARKER_CACHE.get(now, atlas, includeStructureMarkers, MARKER_BUILDER);
		if (snapshot.count == 0) return;

		double radians = Math.toRadians(viewport.rotationDegrees());
		double cos = Math.cos(radians);
		double sin = Math.sin(radians);
		double zoom = viewport.zoom();
		double centerX = viewport.centerX();
		double centerY = viewport.centerY();
		double playerX = viewport.playerX();
		double playerZ = viewport.playerZ();
		double innerX = viewport.innerX();
		double innerY = viewport.innerY();
		double innerSize = viewport.innerSize();
		double minX = innerX + MARKER_INSET;
		double maxX = innerX + innerSize - MARKER_INSET;
		double minY = innerY + MARKER_INSET;
		double maxY = innerY + innerSize - MARKER_INSET;

		try (GuiQuadBatcher batcher = new GuiQuadBatcher(context.drawContext().getMatrices())) {
			for (int i = 0; i < snapshot.count; i++) {
				double dx = (snapshot.x[i] - playerX) * zoom;
				double dz = (snapshot.z[i] - playerZ) * zoom;
				double screenX = centerX + dx * cos - dz * sin;
				double screenY = centerY + dx * sin + dz * cos;
				boolean structure = snapshot.structure[i];
				boolean clamped = false;
				if (structure) {
					if (!MarkerPolicy.structureVisible(screenX, screenY, innerX, innerY, innerSize, innerSize, MARKER_INSET)) {
						continue;
					}
				} else {
					clamped = MarkerPolicy.waypointClamped(screenX, screenY, innerX, innerY, innerSize, innerSize, MARKER_INSET);
					screenX = Math.max(minX, Math.min(maxX, screenX));
					screenY = Math.max(minY, Math.min(maxY, screenY));
				}
				float alpha = clamped ? CLAMPED_ALPHA : 1.0F;
				drawMarker(batcher, snapshot.textures[i], screenX, screenY, alpha, snapshot.accentRgb[i]);
			}
		}
	}

	private static void drawMarker(GuiQuadBatcher batcher, MarkerTexture texture, double centerX, double centerY,
								   float alpha, int accentRgb) {
		if (texture == null) texture = MarkerTexture.DEFAULT;
		int alphaInt = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
		int mainArgb = (alphaInt << 24) | 0x00FFFFFF;
		double x = centerX + texture.offsetX() * MARKER_SCALE;
		double y = centerY + texture.offsetY() * MARKER_SCALE;
		double width = texture.textureWidth() * MARKER_SCALE;
		double height = texture.textureHeight() * MARKER_SCALE;
		batcher.quad(
			texture.id(), texture.fullTextureWidth(), texture.textureHeight(),
			x, y, 0.0, width, height,
			0.0, 0.0, texture.textureWidth(), texture.textureHeight(),
			mainArgb
		);
		if (texture.accentId() != null && accentRgb >= 0) {
			int accentArgb = (alphaInt << 24) | (accentRgb & 0x00FFFFFF);
			batcher.quad(
				texture.accentId(), texture.fullTextureWidth(), texture.textureHeight(),
				x, y, 0.0, width, height,
				0.0, 0.0, texture.textureWidth(), texture.textureHeight(),
				accentArgb
			);
		}
	}

	private static void buildMarkerSnapshot(WorldAtlasData atlas, boolean includeStructure, MarkerSnapshotCache.Snapshot snapshot) {
		if (atlas instanceof WorldAtlasAccess access) {
			for (Map<Identifier, Pair<Landmark, MarkerTexture>> byId : access.glimpse$getLandmarkMarkers().values()) {
				if (byId == null) continue;
				for (Pair<Landmark, MarkerTexture> pair : byId.values()) {
					if (pair != null) addMarker(snapshot, pair.left(), pair.right(), false);
				}
			}
			if (includeStructure) {
				for (Map.Entry<Landmark, MarkerTexture> entry : access.glimpse$getStructureMarkers().entrySet()) {
					MarkerTexture texture = entry.getValue();
					if (texture == null) continue;
					if (1 >= texture.nearClip() && 1 <= texture.farClip()) {
						addMarker(snapshot, entry.getKey(), texture, true);
					}
				}
			}
			return;
		}
		Map<Landmark, MarkerTexture> markers = includeStructure ? atlas.getAllMarkers(1) : atlas.getEditableLandmarks();
		for (Map.Entry<Landmark, MarkerTexture> entry : markers.entrySet()) {
			addMarker(snapshot, entry.getKey(), entry.getValue(), false);
		}
	}

	private static void addMarker(MarkerSnapshotCache.Snapshot snapshot, Landmark landmark, MarkerTexture texture, boolean structure) {
		if (landmark == null) return;
		BlockPos pos = landmark.get(LandmarkComponentTypes.POS);
		if (pos == null) return;
		Integer color = landmark.get(LandmarkComponentTypes.COLOR);
		int accentRgb = color == null ? -1 : (color & 0x00FFFFFF);
		snapshot.add(pos.getX() + 0.5, pos.getZ() + 0.5, texture == null ? MarkerTexture.DEFAULT : texture, accentRgb, structure);
	}

	static void drawFriends(HudLayerRenderContext context) {
		ClientWorld world = context.layerContext().world();
		ClientPlayerEntity self = context.layerContext().player();
		if (world == null || self == null) return;

		UUID selfUuid = SurveyorClient.getClientUuid();
		HudViewport viewport = context.viewport();
		List<FriendSnapshotCache.Entry> friends = FRIEND_CACHE.get(System.nanoTime(), world, () -> {
			Map<UUID, PlayerSummary> online = SurveyorClient.getFriends();
			if (online == null || online.isEmpty()) return List.of();
			List<FriendSnapshotCache.Entry> entries = new ArrayList<>(online.size());
			for (Map.Entry<UUID, PlayerSummary> entry : online.entrySet()) {
				UUID uuid = entry.getKey();
				PlayerSummary friend = entry.getValue();
				if (!FriendFilter.isShown(uuid, selfUuid, friend, world.getRegistryKey())) continue;
				entries.add(new FriendSnapshotCache.Entry(uuid, friend.pos().getX(), friend.pos().getZ()));
			}
			return List.copyOf(entries);
		});
		if (friends.isEmpty()) return;

		double radians = Math.toRadians(viewport.rotationDegrees());
		double cos = Math.cos(radians);
		double sin = Math.sin(radians);
		double zoom = viewport.zoom();
		double centerX = viewport.centerX();
		double centerY = viewport.centerY();
		double playerX = viewport.playerX();
		double playerZ = viewport.playerZ();
		double minX = viewport.innerX() + FRIEND_INSET;
		double maxX = viewport.innerRight() - FRIEND_INSET;
		double minY = viewport.innerY() + FRIEND_INSET;
		double maxY = viewport.innerBottom() - FRIEND_INSET;
		MatrixStack matrices = context.drawContext().getMatrices();
		try (GuiQuadBatcher batcher = new GuiQuadBatcher(matrices)) {
			for (FriendSnapshotCache.Entry friend : friends) {
				double dx = (friend.x() - playerX) * zoom;
				double dz = (friend.z() - playerZ) * zoom;
				double screenX = centerX + dx * cos - dz * sin;
				double screenY = centerY + dx * sin + dz * cos;
				double clampedX = Math.max(minX, Math.min(maxX, screenX));
				double clampedY = Math.max(minY, Math.min(maxY, screenY));
				boolean clamped = clampedX != screenX || clampedY != screenY;
				int argb = clamped ? FRIEND_TINT_CLAMPED : FRIEND_TINT;
				HudChrome.drawPlayerIcon(batcher, matrices, clampedX, clampedY, 0.0, FRIEND_SCALE, argb);
			}
		}
	}
}
