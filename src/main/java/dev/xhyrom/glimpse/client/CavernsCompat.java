package dev.xhyrom.glimpse.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * Optional bridge to Antique Atlas: Caverns. Caverns is only referenced by
 * name so Glimpse builds, loads and runs without it.
 */
final class CavernsCompat {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final String FACADE = "dev.xhyrom.caverns.CavernsHud";

	private static boolean resolved;
	private static boolean available;
	private static Method isActive;
	private static Method render;
	private static Method renderInBounds;
	private static Method badge;

	private CavernsCompat() {
	}

	private static void resolve() {
		if (resolved) return;
		resolved = true;
		if (!FabricLoader.getInstance().isModLoaded("antique_atlas_caverns")) return;
		try {
			Class<?> facade = Class.forName(FACADE);
			isActive = facade.getMethod("isActive", MinecraftClient.class);
			render = facade.getMethod("render", DrawContext.class, MinecraftClient.class);
			try {
				renderInBounds = facade.getMethod("renderInBounds", DrawContext.class, MinecraftClient.class,
					double.class, double.class, double.class, double.class);
			} catch (NoSuchMethodException ignored) {
				renderInBounds = null;
			}
			badge = facade.getMethod("badge", MinecraftClient.class);
			available = true;
		} catch (ReflectiveOperationException | LinkageError e) {
			LOGGER.warn("[Antique Atlas: Glimpse] Installed Antique Atlas: Caverns has no compatible HUD bridge; staying on the surface map.", e);
		}
	}

	static boolean isActive(@Nullable MinecraftClient client) {
		if (client == null) return false;
		resolve();
		if (!available) return false;
		try {
			return Boolean.TRUE.equals(isActive.invoke(null, client));
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			fail("checking whether to show caves", e);
			return false;
		}
	}

	static void render(DrawContext context, @Nullable MinecraftClient client,
					   double minX, double minZ, double maxX, double maxZ) {
		if (client == null) return;
		resolve();
		if (!available) return;
		try {
			if (renderInBounds != null) {
				renderInBounds.invoke(null, context, client, minX, minZ, maxX, maxZ);
			} else {
				render.invoke(null, context, client);
			}
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			fail("rendering caves", e);
		}
	}

	static @Nullable Text badge(@Nullable MinecraftClient client) {
		if (client == null) return null;
		resolve();
		if (!available) return null;
		try {
			return (Text) badge.invoke(null, client);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			fail("building the cave badge", e);
			return null;
		}
	}

	private static void fail(String phase, Throwable error) {
		if (!available) return;
		available = false;
		LOGGER.warn("[Antique Atlas: Glimpse] Antique Atlas: Caverns failed while {}; staying on the surface map.", phase, error);
	}
}
