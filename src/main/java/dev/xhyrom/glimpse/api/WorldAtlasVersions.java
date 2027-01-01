package dev.xhyrom.glimpse.api;

/**
 * Tile version counters implemented by the WorldAtlasData mixin.
 */
public interface WorldAtlasVersions {
	int glimpse$chunkVersion(long chunkKey);

	int glimpse$structureVersion();
}
