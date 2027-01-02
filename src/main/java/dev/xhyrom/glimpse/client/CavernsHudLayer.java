package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.api.HudLayer;
import dev.xhyrom.glimpse.api.HudLayerContext;
import dev.xhyrom.glimpse.api.HudLayerRenderContext;
import dev.xhyrom.glimpse.api.HudViewport;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Shows Antique Atlas: Caverns' "Caves at Y" slice while the player is
 * underground, when Caverns is installed.
 */
public final class CavernsHudLayer implements HudLayer {
	private static final Identifier ID = Glimpse.id("caverns");

	@Override
	public Identifier id() {
		return ID;
	}

	@Override
	public int priority() {
		return 100;
	}

	@Override
	public boolean isActive(HudLayerContext context) {
		return GlimpseConfig.get().autoCaves && CavernsCompat.isActive(context.client());
	}

	@Override
	public void render(HudLayerRenderContext context) {
		HudViewport viewport = context.viewport();
		double half = viewport.innerSize() / 2.0;
		double radians = Math.toRadians(viewport.rotationDegrees());
		double extent = Math.abs(Math.cos(radians)) + Math.abs(Math.sin(radians));
		double radius = half * extent / viewport.zoom() + GlimpseConstants.TILE_BLOCKS;
		MatrixStack matrices = context.drawContext().getMatrices();
		context.map().push(matrices);
		try {
			CavernsCompat.render(
				context.drawContext(), context.layerContext().client(),
				viewport.playerX() - radius, viewport.playerZ() - radius,
				viewport.playerX() + radius, viewport.playerZ() + radius
			);
		} finally {
			context.map().pop(matrices);
		}
	}

	@Override
	public @Nullable Text badge(HudLayerContext context) {
		return CavernsCompat.badge(context.client());
	}

	@Override
	public boolean showsStructureMarkers() {
		return false;
	}
}
