package dev.xhyrom.glimpse.api;

import dev.xhyrom.glimpse.core.HudMath;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLayersTest {
	private final List<Identifier> registered = new ArrayList<>();
	private final List<String> calls = new ArrayList<>();

	@AfterEach
	void cleanup() {
		registered.forEach(HudLayers::unregister);
	}

	private HudLayer layer(String id, int priority, boolean active, boolean throwsInActive, boolean throwsInRender) {
		Identifier identifier = Identifier.of("glimpse_test", id);
		registered.add(identifier);
		return new HudLayer() {
			@Override
			public Identifier id() {
				return identifier;
			}

			@Override
			public int priority() {
				return priority;
			}

			@Override
			public boolean isActive(HudLayerContext context) {
				if (throwsInActive) throw new IllegalStateException("active boom");
				return active;
			}

			@Override
			public void render(HudLayerRenderContext context) {
				if (throwsInRender) throw new IllegalStateException("render boom");
			}
		};
	}

	private static HudLayerContext context() {
		return new HudLayerContext(null, null, null, null, 0.0);
	}

	@Test
	void ordersByPriorityAndExcludesInactive() {
		HudLayers.register(layer("surface", 0, true, false, false));
		HudLayers.register(layer("cave", 10, false, false, false));
		HudLayers.register(layer("other", 5, true, false, false));

		List<String> ids = HudLayers.activeLayers(context()).stream()
			.map(HudLayer::id)
			.map(Identifier::getPath)
			.toList();

		assertEquals(List.of("other", "surface"), ids);
		assertEquals("other", HudLayers.active(context()).orElseThrow().id().getPath());
	}

	@Test
	void snapshotIsReusedUntilLayersChange() {
		HudLayers.register(layer("cached_a", 0, true, false, false));
		List<HudLayer> first = HudLayers.snapshot();
		List<HudLayer> second = HudLayers.snapshot();
		assertTrue(first == second);

		HudLayers.register(layer("cached_b", 5, true, false, false));
		List<HudLayer> after = HudLayers.snapshot();
		assertTrue(first != after);
		assertEquals("cached_b", after.get(0).id().getPath());
	}

	@Test
	void sameIdReplacesEarlierLayer() {
		HudLayers.register(layer("x", 0, true, false, false));
		HudLayers.register(layer("x", 10, true, false, false));

		assertEquals(1, HudLayers.snapshot().stream().filter(layer -> layer.id().getPath().equals("x")).count());
		assertEquals(10, HudLayers.snapshot().stream().filter(layer -> layer.id().getPath().equals("x")).findFirst().orElseThrow().priority());
	}

	@Test
	void unregisterRemovesLayer() {
		HudLayer surface = layer("surface", 0, true, false, false);
		HudLayers.register(layer("other", 5, true, false, false));
		HudLayers.register(surface);

		HudLayers.unregister(Identifier.of("glimpse_test", "other"));

		assertEquals(List.of("surface"), HudLayers.activeLayers(context()).stream().map(HudLayer::id).map(Identifier::getPath).toList());
	}

	@Test
	void dispatchFallsBackOnActiveAndRenderExceptions() {
		HudLayers.register(layer("surface", 0, true, false, false));
		HudLayers.register(layer("broken_active", 20, true, true, false));
		HudLayers.register(layer("broken_render", 10, true, false, true));

		Optional<HudLayer> rendered = HudLayers.dispatch(context(), null, (layer, renderContext) -> {
			calls.add("render:" + layer.id().getPath());
			layer.render(renderContext);
		});

		assertEquals(Optional.of("surface"), rendered.map(layer -> layer.id().getPath()));
		assertEquals(List.of("render:broken_render", "render:surface"), calls);
	}

	@Test
	void dispatchReturnsEmptyWhenNothingSucceeds() {
		HudLayers.register(layer("broken_active", 20, true, true, false));
		HudLayers.register(layer("inactive", 10, false, false, false));

		Optional<HudLayer> rendered = HudLayers.dispatch(context(), null, (layer, renderContext) -> layer.render(renderContext));

		assertTrue(rendered.isEmpty());
	}

	@Test
	void dispatchFallsBackWhenALayerWasBuiltAgainstAnotherVersion() {
		HudLayers.register(layer("surface", 0, true, false, false));
		HudLayers.register(layer("outdated", 10, true, false, false));

		Optional<HudLayer> rendered = HudLayers.dispatch(context(), null, (layer, renderContext) -> {
			if (layer.id().getPath().equals("outdated")) throw new NoSuchMethodError("gone");
		});

		assertEquals(Optional.of("surface"), rendered.map(layer -> layer.id().getPath()));
	}

	@Test
	void failingBadgeIsAskedOnceAndHidden() {
		Identifier identifier = Identifier.of("glimpse_test", "bad_badge");
		registered.add(identifier);
		HudLayer layer = new HudLayer() {
			@Override
			public Identifier id() {
				return identifier;
			}

			@Override
			public boolean isActive(HudLayerContext context) {
				return true;
			}

			@Override
			public void render(HudLayerRenderContext context) {
			}

			@Override
			public Text badge(HudLayerContext context) {
				calls.add("badge");
				throw new IllegalStateException("badge boom");
			}
		};
		HudLayers.register(layer);

		assertNull(HudLayers.badge(layer, context()));
		assertNull(HudLayers.badge(layer, context()));
		assertEquals(List.of("badge"), calls);
		assertEquals(Optional.of(layer), HudLayers.active(context()));
	}

	@Test
	void projectionMatchesCoreMath() {
		HudViewport viewport = new HudViewport(52, 16, 96, 100, 64, 10, 20, 1.0, HudMath.rotationDegrees(0));
		HudMapTransform map = new HudMapTransform(viewport);

		HudMath.Point ahead = map.project(10, 30);
		assertEquals(100.0, ahead.x(), 1e-9);
		assertEquals(54.0, ahead.y(), 1e-9);

		HudMath.Point east = map.project(20, 20);
		assertEquals(90.0, east.x(), 1e-9);
		assertEquals(64.0, east.y(), 1e-9);
	}
}
