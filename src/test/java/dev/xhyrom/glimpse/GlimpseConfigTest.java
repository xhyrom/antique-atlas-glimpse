package dev.xhyrom.glimpse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlimpseConfigTest {
	@Test
	void defaultsToNorthUpWithAutoCaves(@TempDir Path directory) {
		GlimpseConfig config = GlimpseConfig.load(directory, "defaults");

		assertFalse(config.rotate);
		assertTrue(config.autoCaves);
		assertTrue(config.enabled);
	}

	@Test
	void outOfRangeValuesLoadAndAreClamped(@TempDir Path directory) throws IOException {
		Files.writeString(directory.resolve("out-of-range.toml"), "mapSize = 500\nmargin = -5\nzoom = 40.0\n");

		GlimpseConfig config = GlimpseConfig.load(directory, "out-of-range");

		assertEquals(192, config.safeMapSize());
		assertEquals(0, config.safeMargin());
		assertEquals(3.0, config.safeZoom());
	}

	@Test
	void runtimeChangesSurviveReload(@TempDir Path directory) throws IOException {
		GlimpseConfig config = GlimpseConfig.load(directory, "before-reload");
		config.setEnabled(false);
		config.setZoom(1.25);
		config.save();

		Files.copy(directory.resolve("before-reload.toml"), directory.resolve("after-reload.toml"));
		GlimpseConfig reloaded = GlimpseConfig.load(directory, "after-reload");

		assertFalse(reloaded.enabled);
		assertEquals(1.25, reloaded.zoom);
	}
}
