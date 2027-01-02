package dev.xhyrom.glimpse.mixin;

import com.google.common.collect.Multimap;
import dev.xhyrom.glimpse.api.WorldAtlasAccess;
import dev.xhyrom.glimpse.api.WorldAtlasVersions;
import folk.sisby.antique_atlas.MarkerTexture;
import folk.sisby.antique_atlas.TileTexture;
import folk.sisby.antique_atlas.WorldAtlasData;
import folk.sisby.surveyor.WorldSummary;
import folk.sisby.surveyor.landmark.Landmark;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.gen.structure.Structure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(WorldAtlasData.class)
public abstract class WorldAtlasDataMixin implements WorldAtlasAccess, WorldAtlasVersions {
	@Shadow
	@Final
	protected Map<ChunkPos, TileTexture> biomeTiles;

	@Unique
	private final Long2IntOpenHashMap glimpse$chunkVersions = new Long2IntOpenHashMap();

	@Unique
	private int glimpse$globalVersion;

	@Unique
	private int glimpse$structureVersion;

	@Accessor("landmarkMarkers")
	@Override
	public abstract Map<UUID, Map<Identifier, Pair<Landmark, MarkerTexture>>> glimpse$getLandmarkMarkers();

	@Accessor("structureMarkers")
	@Override
	public abstract Map<Landmark, MarkerTexture> glimpse$getStructureMarkers();

	@Override
	public int glimpse$chunkVersion(long chunkKey) {
		return glimpse$chunkVersions.getOrDefault(chunkKey, 0);
	}

	@Override
	public int glimpse$structureVersion() {
		return glimpse$structureVersion;
	}

	@Redirect(
		method = "tick",
		at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
	)
	private Object glimpse$onTickPut(Map<?, ?> map, Object key, Object value) {
		Object previous = ((Map<Object, Object>) map).put(key, value);
		if (map == this.biomeTiles && key instanceof ChunkPos pos) {
			glimpse$chunkVersions.put(pos.toLong(), ++glimpse$globalVersion);
		}
		return previous;
	}

	@Inject(method = "onStructuresAdded", at = @At("RETURN"))
	private void glimpse$onStructuresAdded(WorldSummary summary, Multimap<RegistryKey<Structure>, ChunkPos> starts, CallbackInfo ci) {
		glimpse$structureVersion++;
	}
}
