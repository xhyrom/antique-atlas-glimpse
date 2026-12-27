package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.core.HudMath;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class GlimpseKeybinds {
	private static final String CATEGORY = "key.antique_atlas_glimpse.category";

	public static final KeyBinding TOGGLE = new KeyBinding("key.antique_atlas_glimpse.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
	public static final KeyBinding ZOOM_IN = new KeyBinding("key.antique_atlas_glimpse.zoom_in", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, CATEGORY);
	public static final KeyBinding ZOOM_OUT = new KeyBinding("key.antique_atlas_glimpse.zoom_out", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, CATEGORY);

	private GlimpseKeybinds() {
	}

	public static void init() {
		KeyBindingHelper.registerKeyBinding(TOGGLE);
		KeyBindingHelper.registerKeyBinding(ZOOM_IN);
		KeyBindingHelper.registerKeyBinding(ZOOM_OUT);
		ClientTickEvents.END_CLIENT_TICK.register(GlimpseKeybinds::tick);
	}

	private static void tick(MinecraftClient client) {
		GlimpseConfig config = GlimpseConfig.INSTANCE;
		boolean changed = false;
		while (TOGGLE.wasPressed()) {
			config.setEnabled(!config.enabled);
			changed = true;
		}
		while (ZOOM_IN.wasPressed()) {
			config.setZoom(HudMath.zoomIn(config.safeZoom()));
			changed = true;
		}
		while (ZOOM_OUT.wasPressed()) {
			config.setZoom(HudMath.zoomOut(config.safeZoom()));
			changed = true;
		}
		if (changed) {
			config.save();
		}
	}
}
