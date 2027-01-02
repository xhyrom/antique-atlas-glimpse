package dev.xhyrom.glimpse.api;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Registry for HUD map layers. The built-in surface layer has priority 0; an
 * add-on can register a higher-priority layer (for example a cave layer) and
 * take over while its {@link HudLayer#isActive(HudLayerContext)} returns true.
 */
public final class HudLayers {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");
	private static final List<HudLayer> LAYERS = new ArrayList<>();
	private static final List<LayerEntry> ENTRIES = new ArrayList<>();
	private static final Map<HudLayer, Identifier> IDS = new IdentityHashMap<>();
	private static final Set<Identifier> FAILED = ConcurrentHashMap.newKeySet();
	private static final Set<Identifier> FAILED_BADGES = ConcurrentHashMap.newKeySet();
	private static volatile List<HudLayer> cachedSnapshot = List.of();
	private static volatile List<LayerEntry> cachedEntries = List.of();

	private record LayerEntry(HudLayer layer, Identifier id) {
	}

	private HudLayers() {
	}

	public static void register(HudLayer layer) {
		Objects.requireNonNull(layer, "layer");
		Identifier id = Objects.requireNonNull(layer.id(), "layer.id");
		LAYERS.removeIf(existing -> existing.id().equals(id));
		FAILED.remove(id);
		FAILED_BADGES.remove(id);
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
		List<LayerEntry> entries = new ArrayList<>(LAYERS.size());
		Map<HudLayer, Identifier> ids = new IdentityHashMap<>();
		for (HudLayer layer : LAYERS) {
			Identifier id = layer.id();
			entries.add(new LayerEntry(layer, id));
			ids.put(layer, id);
		}
		entries.sort(Comparator.comparingInt((LayerEntry entry) -> entry.layer.priority()).reversed());
		IDS.clear();
		IDS.putAll(ids);
		List<HudLayer> sorted = new ArrayList<>(entries.size());
		for (LayerEntry entry : entries) sorted.add(entry.layer);
		cachedEntries = List.copyOf(entries);
		cachedSnapshot = List.copyOf(sorted);
	}

	public static List<HudLayer> snapshot() {
		return cachedSnapshot;
	}

	public static List<HudLayer> activeLayers(HudLayerContext context) {
		List<HudLayer> active = new ArrayList<>();
		for (LayerEntry entry : cachedEntries) {
			if (isActive(entry, context)) active.add(entry.layer);
		}
		return List.copyOf(active);
	}

	public static Optional<HudLayer> active(HudLayerContext context) {
		for (LayerEntry entry : cachedEntries) {
			if (isActive(entry, context)) return Optional.of(entry.layer);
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
		for (LayerEntry entry : cachedEntries) {
			if (!isActive(entry, context)) continue;
			try {
				action.accept(entry.layer, renderContext);
				return Optional.of(entry.layer);
			} catch (RuntimeException | LinkageError e) {
				fail(entry, "render", e);
			}
		}
		return Optional.empty();
	}

	/** The layer's badge, or null once building it has failed. */
	public static @Nullable Text badge(HudLayer layer, HudLayerContext context) {
		Identifier id = IDS.get(layer);
		if (id == null) id = layer.id();
		if (FAILED_BADGES.contains(id)) return null;
		try {
			return layer.badge(context);
		} catch (RuntimeException | LinkageError e) {
			FAILED_BADGES.add(id);
			LOGGER.warn("[Antique Atlas: Glimpse] HUD layer '{}' failed while building its badge; hiding the badge.", id, e);
			return null;
		}
	}

	private static boolean isActive(LayerEntry entry, HudLayerContext context) {
		if (FAILED.contains(entry.id)) return false;
		try {
			return entry.layer.isActive(context);
		} catch (RuntimeException | LinkageError e) {
			fail(entry, "activation", e);
			return false;
		}
	}

	private static void fail(LayerEntry entry, String phase, Throwable e) {
		if (FAILED.add(entry.id)) {
			LOGGER.warn("[Antique Atlas: Glimpse] HUD layer '{}' failed during {}; disabling it and falling back.", entry.id, phase, e);
		}
	}
}
