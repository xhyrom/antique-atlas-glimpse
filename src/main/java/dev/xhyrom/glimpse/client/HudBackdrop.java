package dev.xhyrom.glimpse.client;

import dev.xhyrom.glimpse.Glimpse;
import dev.xhyrom.glimpse.core.BackdropImages;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pre-composes the HUD parchment tiles and nine-slice frame into cached
 * dynamic textures so each frame costs a couple of draw calls. Sources,
 * failures and composed textures are cached until a resource reload.
 */
public final class HudBackdrop {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final Identifier PARCHMENT_SOURCE = Glimpse.id("textures/gui/hud_parchment.png");
	private static final Identifier FRAME_SOURCE = Glimpse.id("textures/gui/hud_frame.png");
	private static final int FRAME_SLICE = 8;
	private static final int MAX_CACHED_SIZES = 8;
	private static final String TEXTURE_PREFIX = "glimpse/backdrop";

	private static final Map<Identifier, Source> SOURCES = new HashMap<>();
	private static final Set<Identifier> FAILED = new HashSet<>();
	private static final List<Entry> PARCHMENT_CACHE = new ArrayList<>();
	private static final List<Entry> FRAME_CACHE = new ArrayList<>();
	private static boolean failureLogged;

	private HudBackdrop() {
	}

	private record Entry(int width, int height, Identifier id, NativeImageBackedTexture texture) {
	}

	private record Source(int width, int height, int[] pixels) {
	}

	public static void reload() {
		for (Entry entry : PARCHMENT_CACHE) destroy(entry);
		for (Entry entry : FRAME_CACHE) destroy(entry);
		PARCHMENT_CACHE.clear();
		FRAME_CACHE.clear();
		SOURCES.clear();
		FAILED.clear();
		failureLogged = false;
	}

	private static void destroy(Entry entry) {
		MinecraftClient.getInstance().getTextureManager().destroyTexture(entry.id());
	}

	static @Nullable Identifier parchment(int width, int height) {
		return get(PARCHMENT_SOURCE, PARCHMENT_CACHE, width, height, false);
	}

	static @Nullable Identifier frame(int width, int height) {
		return get(FRAME_SOURCE, FRAME_CACHE, width, height, true);
	}

	private static @Nullable Identifier get(Identifier sourceId, List<Entry> cache, int width, int height, boolean frame) {
		for (int i = 0; i < cache.size(); i++) {
			Entry entry = cache.get(i);
			if (entry.width() == width && entry.height() == height) {
				if (i != cache.size() - 1) {
					cache.remove(i);
					cache.add(entry);
				}
				return entry.id();
			}
		}
		if (FAILED.contains(sourceId)) return null;
		try {
			Source source = source(sourceId);
			int[] pixels = frame
				? BackdropImages.frame(source.pixels(), source.width(), source.height(), FRAME_SLICE, width, height)
				: BackdropImages.tile(source.pixels(), source.width(), source.height(), width, height);
			Entry entry = register(pixels, width, height);
			cache(cache, entry);
			return entry.id();
		} catch (IOException | RuntimeException e) {
			FAILED.add(sourceId);
			logFailure(e);
			return null;
		}
	}

	private static Source source(Identifier id) throws IOException {
		Source cached = SOURCES.get(id);
		if (cached != null) return cached;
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
			Source source = new Source(width, height, pixels);
			SOURCES.put(id, source);
			return source;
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
		return new Entry(width, height, id, texture);
	}

	private static void cache(List<Entry> cache, Entry entry) {
		while (cache.size() >= MAX_CACHED_SIZES) {
			Entry oldest = cache.remove(0);
			destroy(oldest);
		}
		cache.add(entry);
	}

	private static void logFailure(Throwable error) {
		if (!failureLogged) {
			failureLogged = true;
			LOGGER.warn("[Antique Atlas: Glimpse] Could not build cached HUD backdrop; using tiled fallback.", error);
		}
	}
}
