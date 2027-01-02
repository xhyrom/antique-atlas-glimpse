package dev.xhyrom.glimpse.api;

import folk.sisby.antique_atlas.MarkerTexture;
import folk.sisby.surveyor.landmark.Landmark;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.UUID;

/**
 * Accessor implemented by the WorldAtlasData mixin so Glimpse can read all
 * waypoint and structure markers without copying Antique Atlas maps.
 */
public interface WorldAtlasAccess {
	Map<UUID, Map<Identifier, Pair<Landmark, MarkerTexture>>> glimpse$getLandmarkMarkers();

	Map<Landmark, MarkerTexture> glimpse$getStructureMarkers();
}
