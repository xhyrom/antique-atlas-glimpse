package dev.xhyrom.glimpse.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.api.HudMapTransform;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import dev.xhyrom.glimpse.core.HudLayout;
import dev.xhyrom.glimpse.core.HudMath;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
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

		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		map.withClip(() -> {
			HudChrome.drawBackdrop(context, layout, map);
			HudChrome.drawPlayerArrow(context, layout, HudMath.playerArrowRotation(yaw, config.rotate));
		});
		HudChrome.drawFrame(context, layout);
		if (config.showCompass) HudChrome.drawCompass(context, layout, rotation);
		if (config.showCoordinates) HudChrome.drawCoordinates(context, layout, player);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
