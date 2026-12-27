package dev.xhyrom.glimpse.client;

import folk.sisby.surveyor.PlayerSummary;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Decides which of Surveyor's group members belong on the HUD. */
final class FriendFilter {
	private FriendFilter() {
	}

	static boolean isShown(UUID uuid, UUID self, @Nullable PlayerSummary friend, RegistryKey<World> dimension) {
		return !uuid.equals(self) && friend != null && friend.online() && friend.dimension().equals(dimension);
	}
}
