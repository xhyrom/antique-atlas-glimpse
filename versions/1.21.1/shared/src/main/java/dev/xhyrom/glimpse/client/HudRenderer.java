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
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

public final class HudRenderer {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");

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

		GlimpseConfig config = GlimpseConfig.INSTANCE;
		int mapSize = config.safeMapSize();
		int margin = config.safeMargin();
		double zoom = config.safeZoom();
		HudLayout layout = HudLayout.compute(context.getScaledWindowWidth(), mapSize, margin, GlimpseConstants.FRAME_BORDER);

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
		map.withClip(() -> {
			HudChrome.drawBackdrop(context, layout, map);
			HudLayers.dispatch(layerContext, renderContext, HudLayer::render)
				.ifPresent(layer -> renderedLayer[0] = layer);
			HudChrome.drawPlayerArrow(context, layout, HudMath.playerArrowRotation(yaw, config.rotate));
		});
		HudChrome.drawFrame(context, layout);
		if (config.showCompass) HudChrome.drawCompass(context, layout, rotation);
		if (renderedLayer[0] != null) {
			Text badge = badgeOf(renderedLayer[0], layerContext);
			if (badge != null) HudChrome.drawBadge(context, layout, badge);
		}
		if (config.showCoordinates) HudChrome.drawCoordinates(context, layout, player);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private static @Nullable Text badgeOf(HudLayer layer, HudLayerContext context) {
		try {
			return layer.badge(context);
		} catch (RuntimeException e) {
			LOGGER.warn("[Antique Atlas: Glimpse] HUD layer '{}' failed while building its badge; hiding the badge.", layer.id(), e);
			return null;
		}
	}
}
