package dev.xhyrom.glimpse.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.api.HudLayer;
import dev.xhyrom.glimpse.api.HudLayerContext;
import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudLayers;
import dev.xhyrom.glimpse.api.HudMapTransform;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudLayout;
import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.antique_atlas.WorldAtlasData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public final class HudRenderer {
	private HudRenderer() {
	}

	public static void renderIfVisible(DrawContext context, double tickDelta, boolean debugHudOpen) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!HudVisibility.shouldRender(client, debugHudOpen)) return;
		render(context, client, tickDelta);
	}

	static void render(DrawContext context, MinecraftClient client, double tickDelta) {
		ClientPlayerEntity player = client.player;
		ClientWorld world = client.world;
		if (player == null || world == null) return;

		GlimpseConfig config = GlimpseConfig.get();
		int mapSize = config.safeMapSize();
		int margin = config.safeMargin();
		double zoom = config.safeZoom();
		HudLayout layout = HudLayout.compute(context.getScaledWindowWidth(), mapSize, margin, GlimpseConstants.FRAME_BORDER, topOffset(player, margin));

		double playerX = MathHelper.lerp(tickDelta, player.prevX, player.getX());
		double playerZ = MathHelper.lerp(tickDelta, player.prevZ, player.getZ());
		float yaw = player.getYaw((float) tickDelta);
		double rotation = config.rotate ? HudMath.rotationDegrees(yaw) : 0.0;
		HudViewport viewport = new HudViewport(
			layout.inner().x(),
			layout.inner().y(),
			layout.mapSize(),
			layout.centerX(),
			layout.centerY(),
			playerX,
			playerZ,
			zoom,
			rotation
		);
		HudMapTransform map = new HudMapTransform(viewport);
		WorldAtlasData atlasData = WorldAtlasData.getOrCreate(world.getRegistryKey());
		HudLayerContext layerContext = new HudLayerContext(client, player, world, atlasData, tickDelta);
		HudLayerRenderContext renderContext = new HudLayerRenderContext(context, viewport, map, layerContext);

		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		HudLayer[] renderedLayer = new HudLayer[1];
		map.withClip(context, () -> {
			HudChrome.drawBackdrop(context, layout, map);
			HudLayers.dispatch(layerContext, renderContext, HudLayer::render)
				.ifPresent(layer -> renderedLayer[0] = layer);
			HudLayer activeLayer = renderedLayer[0];
			if (config.showMarkers) HudOverlays.drawMarkers(renderContext, activeLayer == null || activeLayer.showsStructureMarkers());
			if (config.showPlayers) HudOverlays.drawFriends(renderContext);
			HudChrome.drawPlayerArrow(context, layout, HudMath.playerArrowRotation(yaw, config.rotate));
		});
		HudChrome.drawFrame(context, layout);
		if (config.showCompass) HudChrome.drawCompass(context, layout, rotation);
		if (renderedLayer[0] != null) {
			Text badge = HudLayers.badge(renderedLayer[0], layerContext);
			if (badge != null) HudChrome.drawBadge(context, layout, badge);
		}
		if (config.showCoordinates) HudChrome.drawCoordinates(context, layout, player);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private static int topOffset(ClientPlayerEntity player, int margin) {
		boolean beneficial = false;
		boolean harmful = false;
		for (StatusEffectInstance effect : player.getStatusEffects()) {
			if (!effect.shouldShowIcon()) continue;
			if (effect.getEffectType().value().isBeneficial()) beneficial = true;
			else harmful = true;
		}
		return HudLayout.topOffset(margin, beneficial, harmful);
	}
}
