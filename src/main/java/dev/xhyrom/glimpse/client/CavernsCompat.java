package dev.xhyrom.glimpse.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

/**
 * Optional bridge to Antique Atlas: Caverns. Caverns is only referenced by
 * name so Glimpse builds, loads and runs without it. Resolved methods are
 * unreflected to MethodHandles once to avoid reflective varargs and boxing on
 * the per-frame HUD path.
 */
final class CavernsCompat {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final String FACADE = "dev.xhyrom.caverns.CavernsHud";

	private static boolean resolved;
	private static boolean available;
	private static MethodHandle isActive;
	private static MethodHandle render;
	private static MethodHandle renderInBounds;
	private static MethodHandle badge;
	private static boolean activeFailureLogged;
	private static boolean renderFailureLogged;
	private static boolean badgeFailureLogged;

	private CavernsCompat() {
	}

	private static void resolve() {
		if (resolved) return;
		resolved = true;
		if (!FabricLoader.getInstance().isModLoaded("antique_atlas_caverns")) return;
		try {
			Class<?> facade = Class.forName(FACADE);
			MethodHandles.Lookup lookup = MethodHandles.publicLookup();
			Method activeMethod = facade.getMethod("isActive", MinecraftClient.class);
			Method renderMethod = facade.getMethod("render", DrawContext.class, MinecraftClient.class);
			Method badgeMethod = facade.getMethod("badge", MinecraftClient.class);
			isActive = lookup.unreflect(activeMethod);
			render = lookup.unreflect(renderMethod);
			badge = lookup.unreflect(badgeMethod);
			renderInBounds = null;
			try {
				Method boundsMethod = facade.getMethod("renderInBounds", DrawContext.class, MinecraftClient.class,
					double.class, double.class, double.class, double.class);
				MethodHandle boundsHandle = lookup.unreflect(boundsMethod);
				renderInBounds = boundsHandle;
			} catch (ReflectiveOperationException | LinkageError ignored) {
				renderInBounds = null;
			}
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
			return (boolean) isActive.invoke(client);
		} catch (LinkageError e) {
			disable("checking whether to show caves", e);
			return false;
		} catch (RuntimeException e) {
			if (!activeFailureLogged) {
				activeFailureLogged = true;
				LOGGER.warn("[Antique Atlas: Glimpse] Antique Atlas: Caverns failed while checking whether to show caves; retrying next frame.", e);
			}
			return false;
		} catch (Throwable t) {
			if (t instanceof Error error) throw error;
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
				renderInBounds.invoke(context, client, minX, minZ, maxX, maxZ);
			} else {
				render.invoke(context, client);
			}
		} catch (LinkageError e) {
			disable("rendering caves", e);
		} catch (RuntimeException e) {
			if (!renderFailureLogged) {
				renderFailureLogged = true;
				LOGGER.warn("[Antique Atlas: Glimpse] Antique Atlas: Caverns failed while rendering caves; retrying next frame.", e);
			}
		} catch (Throwable t) {
			if (t instanceof Error error) throw error;
		}
	}

	static @Nullable Text badge(@Nullable MinecraftClient client) {
		if (client == null) return null;
		resolve();
		if (!available) return null;
		try {
			return (Text) badge.invoke(client);
		} catch (LinkageError e) {
			disable("building the cave badge", e);
			return null;
		} catch (RuntimeException e) {
			if (!badgeFailureLogged) {
				badgeFailureLogged = true;
				LOGGER.warn("[Antique Atlas: Glimpse] Antique Atlas: Caverns failed while building the cave badge; hiding the badge.", e);
			}
			return null;
		} catch (Throwable t) {
			if (t instanceof Error error) throw error;
			return null;
		}
	}

	private static void disable(String phase, Throwable error) {
		if (!available) return;
		available = false;
		LOGGER.warn("[Antique Atlas: Glimpse] Antique Atlas: Caverns failed while {}; staying on the surface map.", phase, error);
	}
}
