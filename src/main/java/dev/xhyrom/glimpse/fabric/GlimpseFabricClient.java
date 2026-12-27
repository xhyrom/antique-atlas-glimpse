package dev.xhyrom.glimpse.fabric;

import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.api.HudLayers;
import dev.xhyrom.glimpse.client.CavernsHudLayer;
import dev.xhyrom.glimpse.client.GlimpseKeybinds;
import dev.xhyrom.glimpse.client.HudRenderer;
import dev.xhyrom.glimpse.client.SurfaceAtlasLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class GlimpseFabricClient implements ClientModInitializer {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");

	@Override
	public void onInitializeClient() {
		GlimpseConfig.get();
		GlimpseKeybinds.init();
		HudLayers.register(new SurfaceAtlasLayer());
		HudLayers.register(new CavernsHudLayer());
		HudRenderCallback.EVENT.register((context, counter) ->
			HudRenderer.renderIfVisible(context, counter.getTickDelta(false), MinecraftClient.getInstance().getDebugHud().shouldShowDebugHud()));
		LOGGER.info("[Antique Atlas: Glimpse] Initialized minimap HUD.");
	}
}
