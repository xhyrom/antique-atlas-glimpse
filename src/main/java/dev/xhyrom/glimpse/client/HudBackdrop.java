package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.core.BackdropImages;
import dev.xhyrom.glimpse.core.GlimpseConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Pre-composes the HUD parchment tiles and nine-slice frame into cached
 * dynamic textures so each frame costs two draw calls instead of dozens to
 * hundreds.
 */
final class HudBackdrop {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final Identifier PARCHMENT_SOURCE = Glimpse.id("textures/gui/hud_parchment.png");
	private static final Identifier FRAME_SOURCE = Glimpse.id("textures/gui/hud_frame.png");
	private static final int FRAME_SLICE = 8;
	private static final int MAX_CACHED_SIZES = 8;
	private static final String TEXTURE_PREFIX = "glimpse/backdrop";

	private static final Map<Long, Entry> PARCHMENT_CACHE = new LinkedHashMap<>();
	private static final Map<Long, Entry> FRAME_CACHE = new LinkedHashMap<>();
	private static boolean failureLogged;

	private HudBackdrop() {
	}

	private record Entry(Identifier id, NativeImageBackedTexture texture) {
	}

	private record Source(int width, int height, int[] pixels) {
	}

	static @Nullable Identifier parchment(int width, int height) {
		long key = key(width, height);
		Entry cached = PARCHMENT_CACHE.get(key);
		if (cached != null) return cached.id();
		try {
			Source source = readSource(PARCHMENT_SOURCE);
			int[] pixels = BackdropImages.tile(source.pixels(), source.width(), source.height(), width, height);
			return cache(PARCHMENT_CACHE, key, register(pixels, width, height));
		} catch (IOException | RuntimeException e) {
			logFailure(e);
			return null;
		}
	}

	static @Nullable Identifier frame(int width, int height) {
		long key = key(width, height);
		Entry cached = FRAME_CACHE.get(key);
		if (cached != null) return cached.id();
		try {
			Source source = readSource(FRAME_SOURCE);
			int[] pixels = BackdropImages.frame(source.pixels(), source.width(), source.height(), FRAME_SLICE, width, height);
			return cache(FRAME_CACHE, key, register(pixels, width, height));
		} catch (IOException | RuntimeException e) {
			logFailure(e);
			return null;
		}
	}

	private static long key(int width, int height) {
		return ((long) width << 32) | (height & 0xFFFFFFFFL);
	}

	private static Source readSource(Identifier id) throws IOException {
		MinecraftClient client = MinecraftClient.getInstance();
		Optional<Resource> resource = client.getResourceManager().getResource(id);
		if (resource.isEmpty()) throw new IOException("Missing HUD texture " + id);
		try (InputStream in = resource.get().getInputStream(); NativeImage image = NativeImage.read(in)) {
			int width = image.getWidth();
			int height = image.getHeight();
			int[] pixels = new int[width * height];
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					pixels[y * width + x] = image.getColor(x, y);
				}
			}
			return new Source(width, height, pixels);
		}
	}

	private static Entry register(int[] pixels, int width, int height) {
		NativeImage image = new NativeImage(NativeImage.Format.RGBA, width, height, false);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				image.setColor(x, y, pixels[y * width + x]);
			}
		}
		NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
		Identifier id = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture(TEXTURE_PREFIX, texture);
		texture.setFilter(false, false);
		return new Entry(id, texture);
	}

	private static Identifier cache(Map<Long, Entry> cache, long key, Entry entry) {
		if (cache.size() >= MAX_CACHED_SIZES) {
			Iterator<Entry> iterator = cache.values().iterator();
			if (iterator.hasNext()) {
				Entry oldest = iterator.next();
				iterator.remove();
				MinecraftClient.getInstance().getTextureManager().destroyTexture(oldest.id());
			}
		}
		cache.put(key, entry);
		return entry.id();
	}

	private static void logFailure(Throwable error) {
		if (!failureLogged) {
			failureLogged = true;
			LOGGER.warn("[Antique Atlas: Glimpse] Could not build cached HUD backdrop; using tiled fallback.", error);
		}
	}
}
