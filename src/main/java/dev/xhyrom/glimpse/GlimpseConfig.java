package dev.xhyrom.glimpse;

import dev.xhyrom.glimpse.core.HudMath;
import folk.sisby.kaleido.api.WrappedConfig;
import folk.sisby.kaleido.lib.quiltconfig.api.annotations.Comment;
import folk.sisby.kaleido.lib.quiltconfig.api.values.TrackedValue;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;
import java.util.List;

@SuppressWarnings("CanBeFinal")
public class GlimpseConfig extends WrappedConfig {
	public static GlimpseConfig get() {
		return Holder.INSTANCE;
	}

	/** Kaleido accepts each id only once per JVM. */
	static GlimpseConfig load(Path configDir, String id) {
		return WrappedConfig.createToml(configDir, "", id, GlimpseConfig.class);
	}

	/** Keeps class loading free of Fabric Loader, so {@link #load} is usable in tests. */
	private static final class Holder {
		private static final GlimpseConfig INSTANCE = load(FabricLoader.getInstance().getConfigDir(), "antique-atlas-glimpse");
	}

	@Comment("Whether the minimap HUD is shown.")
	public boolean enabled = true;

	@Comment("Side length of the inner map in GUI-scaled pixels (48 - 192).")
	public int mapSize = 96;

	@Comment("Zoom in GUI-scaled pixels per block (0.5 = wider view, 3.0 = closer).")
	public double zoom = 1.0;

	@Comment("Distance from the top and right screen edges in GUI-scaled pixels (0 - 64).")
	public int margin = 8;

	@Comment("Rotate the map with the player's facing direction.")
	@Comment("False keeps the map north-up and turns the player arrow instead.")
	public boolean rotate = false;

	@Comment("Draw the N/E/S/W compass letters around the frame.")
	public boolean showCompass = true;

	@Comment("Draw the x, y, z coordinates tag under the frame.")
	public boolean showCoordinates = true;

	@Comment("Draw Antique Atlas waypoint and structure markers on the HUD.")
	public boolean showMarkers = true;

	@Comment("Draw other online players in the current dimension.")
	public boolean showPlayers = true;

	@Comment("Show Antique Atlas: Caverns' Caves at Y layer on the HUD while underground.")
	@Comment("Requires the Antique Atlas: Caverns mod; ignored when it is not installed.")
	public boolean autoCaves = true;

	public int safeMapSize() {
		return HudMath.clampMapSize(mapSize);
	}

	public double safeZoom() {
		return HudMath.clampZoom(zoom);
	}

	public int safeMargin() {
		return HudMath.clampMargin(margin);
	}

	/**
	 * Runtime updates must go through Kaleido's tracked values so the wrapped
	 * field and the value written by {@link #save()} stay in sync.
	 */
	public void setEnabled(boolean value) {
		setTracked("enabled", value);
	}

	public void setZoom(double value) {
		setTracked("zoom", HudMath.clampZoom(value));
	}

	@SuppressWarnings("unchecked")
	private <T> void setTracked(String key, T value) {
		TrackedValue<T> tracked = (TrackedValue<T>) getValue(List.of(key));
		if (tracked == null) {
			throw new IllegalStateException("Missing config value: " + key);
		}
		tracked.setValue(value);
	}
}
