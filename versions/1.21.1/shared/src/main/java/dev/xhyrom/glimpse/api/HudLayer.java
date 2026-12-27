package dev.xhyrom.glimpse.api;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public interface HudLayer {
	Identifier id();

	default int priority() {
		return 0;
	}

	boolean isActive(HudLayerContext context);

	void render(HudLayerRenderContext context);

	default @Nullable Text badge(HudLayerContext context) {
		return null;
	}
}
