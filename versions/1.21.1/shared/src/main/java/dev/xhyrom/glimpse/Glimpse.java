package dev.xhyrom.glimpse;

import net.minecraft.util.Identifier;

public final class Glimpse {
	public static final String ID = "antique_atlas_glimpse";
	public static final String NAME = "Antique Atlas: Glimpse";

	private Glimpse() {
	}

	public static Identifier id(String path) {
		return Identifier.of(ID, path);
	}
}
