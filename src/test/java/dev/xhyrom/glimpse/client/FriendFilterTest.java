package dev.xhyrom.glimpse.client;

import folk.sisby.surveyor.PlayerSummary;
import folk.sisby.surveyor.SurveyorExploration;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendFilterTest {
	private static final RegistryKey<World> HERE = RegistryKey.of(RegistryKeys.WORLD, Identifier.of("glimpse_test", "here"));
	private static final RegistryKey<World> ELSEWHERE = RegistryKey.of(RegistryKeys.WORLD, Identifier.of("glimpse_test", "elsewhere"));
	private static final UUID SELF = new UUID(0, 1);
	private static final UUID OTHER = new UUID(0, 2);

	@Test
	void showsOnlyOnlinePlayersInTheSameDimension() {
		assertTrue(FriendFilter.isShown(OTHER, SELF, friend(HERE, true), HERE));
		assertFalse(FriendFilter.isShown(OTHER, SELF, friend(HERE, false), HERE));
		assertFalse(FriendFilter.isShown(OTHER, SELF, friend(ELSEWHERE, true), HERE));
		assertFalse(FriendFilter.isShown(SELF, SELF, friend(HERE, true), HERE));
		assertFalse(FriendFilter.isShown(OTHER, SELF, null, HERE));
	}

	private static PlayerSummary friend(RegistryKey<World> dimension, boolean online) {
		return new PlayerSummary() {
			@Override
			public SurveyorExploration exploration() {
				return null;
			}

			@Override
			public String username() {
				return "friend";
			}

			@Override
			public RegistryKey<World> dimension() {
				return dimension;
			}

			@Override
			public Vec3d pos() {
				return Vec3d.ZERO;
			}

			@Override
			public float yaw() {
				return 0.0F;
			}

			@Override
			public int viewDistance() {
				return 0;
			}

			@Override
			public boolean online() {
				return online;
			}
		};
	}
}
