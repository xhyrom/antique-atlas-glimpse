package dev.xhyrom.glimpse;

import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.kaleido.api.WrappedConfig;
import folk.sisby.kaleido.lib.quiltconfig.api.annotations.Comment;
import folk.sisby.kaleido.lib.quiltconfig.api.annotations.IntegerRange;
import net.fabricmc.loader.api.FabricLoader;

@SuppressWarnings("CanBeFinal")
public class GlimpseConfig extends WrappedConfig {
	public static final GlimpseConfig INSTANCE = WrappedConfig.createToml(
		FabricLoader.getInstance().getConfigDir(),
		"",
		"antique-atlas-glimpse",
		GlimpseConfig.class
	);

	@Comment("Whether the minimap HUD is shown.")
	public boolean enabled = true;

	@Comment("Side length of the inner map in GUI-scaled pixels.")
	@IntegerRange(min = 48, max = 192)
	public int mapSize = 96;

	@Comment("Zoom in GUI-scaled pixels per block (0.5 = wider view, 3.0 = closer).")
	public double zoom = 1.0;

	@Comment("Distance from the top and right screen edges in GUI-scaled pixels.")
	@IntegerRange(min = 0, max = 64)
	public int margin = 8;

	@Comment("Rotate the map with the player's facing direction (Xaero-style).")
	@Comment("Set to false for a north-up map with a rotating player arrow.")
	public boolean rotate = true;

	@Comment("Draw the N/E/S/W compass letters around the frame.")
	public boolean showCompass = true;

	@Comment("Draw the x, y, z coordinates tag under the frame.")
	public boolean showCoordinates = true;

	@Comment("Draw Antique Atlas waypoint and structure markers on the HUD.")
	public boolean showMarkers = true;

	@Comment("Draw other online players in the current dimension.")
	public boolean showPlayers = true;

	public int safeMapSize() {
		return HudMath.clampMapSize(mapSize);
	}

	public double safeZoom() {
		return HudMath.clampZoom(zoom);
	}

	public int safeMargin() {
		return HudMath.clampMargin(margin);
	}
}
