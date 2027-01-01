package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.GlimpseConfig;
import dev.xhyrom.glimpse.core.HudMath;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class GlimpseKeybinds {
	private static final String CATEGORY = "key.antique_atlas_glimpse.category";
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final ExecutorService SAVE_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "antique-atlas-glimpse-config");
		thread.setDaemon(true);
		return thread;
	});
	private static final AtomicBoolean SAVE_DIRTY = new AtomicBoolean();
	private static final AtomicBoolean SAVE_RUNNING = new AtomicBoolean();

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
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			if (!SAVE_DIRTY.get()) return;
			try {
				synchronized (GlimpseConfig.get()) {
					GlimpseConfig.get().save();
				}
			} catch (RuntimeException e) {
				LOGGER.warn("[Antique Atlas: Glimpse] Could not flush config on shutdown.", e);
			}
		}, "antique-atlas-glimpse-config-flush"));
	}

	private static void tick(MinecraftClient client) {
		GlimpseConfig config = GlimpseConfig.get();
		boolean changed = false;
		synchronized (config) {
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
		}
		if (changed) {
			scheduleSave();
		}
	}

	private static void scheduleSave() {
		SAVE_DIRTY.set(true);
		if (SAVE_RUNNING.compareAndSet(false, true)) {
			SAVE_EXECUTOR.execute(GlimpseKeybinds::runSaveLoop);
		}
	}

	private static void runSaveLoop() {
		try {
			while (SAVE_DIRTY.getAndSet(false)) {
				try {
					synchronized (GlimpseConfig.get()) {
						GlimpseConfig.get().save();
					}
				} catch (RuntimeException e) {
					LOGGER.warn("[Antique Atlas: Glimpse] Could not save config.", e);
				}
			}
		} finally {
			SAVE_RUNNING.set(false);
			if (SAVE_DIRTY.get() && SAVE_RUNNING.compareAndSet(false, true)) {
				SAVE_EXECUTOR.execute(GlimpseKeybinds::runSaveLoop);
			}
		}
	}
}
