package dev.xhyrom.glimpse.fabric;

import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.api.HudLayers;
import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.client.CavernsHudLayer;
import dev.xhyrom.glimpse.client.HudBackdrop;
import dev.xhyrom.glimpse.client.HudChrome;
import dev.xhyrom.glimpse.client.GlimpseKeybinds;
import dev.xhyrom.glimpse.client.HudRenderer;
import dev.xhyrom.glimpse.client.SurfaceAtlasLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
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
		ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public Identifier getFabricId() {
				return Glimpse.id("hud_backdrop");
			}

			@Override
			public void reload(ResourceManager manager) {
				HudBackdrop.reload();
				HudChrome.resetOnReload();
			}
		});
		LOGGER.info("[Antique Atlas: Glimpse] Initialized minimap HUD.");
	}
}
