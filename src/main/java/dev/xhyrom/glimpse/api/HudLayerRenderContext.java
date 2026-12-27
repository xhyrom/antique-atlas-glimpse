package dev.xhyrom.glimpse.api;

import net.minecraft.client.gui.DrawContext;

public record HudLayerRenderContext(
	DrawContext drawContext,
	HudViewport viewport,
	HudMapTransform map,
	HudLayerContext layerContext
) {
}
