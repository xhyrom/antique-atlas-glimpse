package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.GlimpseConfig;
import net.minecraft.client.MinecraftClient;

public final class HudVisibility {
	private HudVisibility() {
	}

	public static boolean shouldRender(boolean hasPlayerAndWorld, boolean enabled, boolean hudHidden, boolean screenOpen, boolean debugHudOpen) {
		return hasPlayerAndWorld && enabled && !hudHidden && !screenOpen && !debugHudOpen;
	}

	public static boolean shouldRender(MinecraftClient client, boolean debugHudOpen) {
		if (client == null) return false;
		return shouldRender(
			client.player != null && client.world != null,
			GlimpseConfig.INSTANCE.enabled,
			client.options.hudHidden,
			client.currentScreen != null,
			debugHudOpen
		);
	}
}
