package dev.xhyrom.glimpse.api;

import folk.sisby.antique_atlas.WorldAtlasData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import org.jetbrains.annotations.Nullable;

public record HudLayerContext(
	@Nullable MinecraftClient client,
	@Nullable ClientPlayerEntity player,
	@Nullable ClientWorld world,
	@Nullable WorldAtlasData atlasData,
	double tickDelta
) {
}
