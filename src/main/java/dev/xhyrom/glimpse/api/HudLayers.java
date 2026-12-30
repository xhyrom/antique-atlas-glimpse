package dev.xhyrom.glimpse.api;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Registry for HUD map layers. The built-in surface layer has priority 0; an
 * add-on can register a higher-priority layer (for example a cave layer) and
 * take over while its {@link HudLayer#isActive(HudLayerContext)} returns true.
 */
public final class HudLayers {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final List<HudLayer> LAYERS = new CopyOnWriteArrayList<>();
	private static final Set<Identifier> FAILED = ConcurrentHashMap.newKeySet();
	private static final Set<Identifier> FAILED_BADGES = ConcurrentHashMap.newKeySet();
	private static volatile List<HudLayer> cachedSnapshot = List.of();

	private HudLayers() {
	}

	public static void register(HudLayer layer) {
		Objects.requireNonNull(layer, "layer");
		Objects.requireNonNull(layer.id(), "layer.id");
		LAYERS.removeIf(existing -> existing.id().equals(layer.id()));
		FAILED.remove(layer.id());
		FAILED_BADGES.remove(layer.id());
		LAYERS.add(layer);
		rebuildSnapshot();
	}

	public static void unregister(@Nullable Identifier id) {
		if (id == null) return;
		LAYERS.removeIf(existing -> existing.id().equals(id));
		FAILED.remove(id);
		FAILED_BADGES.remove(id);
		rebuildSnapshot();
	}

	private static void rebuildSnapshot() {
		List<HudLayer> sorted = new ArrayList<>(LAYERS);
		sorted.sort(Comparator.comparingInt(HudLayer::priority).reversed());
		cachedSnapshot = List.copyOf(sorted);
	}

	public static List<HudLayer> snapshot() {
		return cachedSnapshot;
	}

	public static List<HudLayer> activeLayers(HudLayerContext context) {
		List<HudLayer> active = new ArrayList<>();
		for (HudLayer layer : snapshot()) {
			if (isActive(layer, context)) active.add(layer);
		}
		return List.copyOf(active);
	}

	public static Optional<HudLayer> active(HudLayerContext context) {
		for (HudLayer layer : snapshot()) {
			if (isActive(layer, context)) return Optional.of(layer);
		}
		return Optional.empty();
	}

	/**
	 * Activates layers in priority order and runs {@code action} on the first
	 * one that both activates and completes without error. A layer that throws
	 * is logged once and skipped from then on, so the next layer (ultimately the
	 * built-in surface layer) takes over.
	 */
	public static Optional<HudLayer> dispatch(HudLayerContext context, HudLayerRenderContext renderContext, BiConsumer<HudLayer, HudLayerRenderContext> action) {
		for (HudLayer layer : snapshot()) {
			if (!isActive(layer, context)) continue;
			try {
				action.accept(layer, renderContext);
				return Optional.of(layer);
			} catch (RuntimeException | LinkageError e) {
				fail(layer, "render", e);
			}
		}
		return Optional.empty();
	}

	/** The layer's badge, or null once building it has failed. */
	public static @Nullable Text badge(HudLayer layer, HudLayerContext context) {
		if (FAILED_BADGES.contains(layer.id())) return null;
		try {
			return layer.badge(context);
		} catch (RuntimeException | LinkageError e) {
			FAILED_BADGES.add(layer.id());
			LOGGER.warn("[Antique Atlas: Glimpse] HUD layer '{}' failed while building its badge; hiding the badge.", layer.id(), e);
			return null;
		}
	}

	private static boolean isActive(HudLayer layer, HudLayerContext context) {
		if (FAILED.contains(layer.id())) return false;
		try {
			return layer.isActive(context);
		} catch (RuntimeException | LinkageError e) {
			fail(layer, "activation", e);
			return false;
		}
	}

	private static void fail(HudLayer layer, String phase, Throwable e) {
		if (FAILED.add(layer.id())) {
			LOGGER.warn("[Antique Atlas: Glimpse] HUD layer '{}' failed during {}; disabling it and falling back.", layer.id(), phase, e);
		}
	}
}
