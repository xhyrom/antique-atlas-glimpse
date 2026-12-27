package dev.xhyrom.glimpse.fabric;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class GlimpseFabricClient implements ClientModInitializer {
	private static final Logger LOGGER = LogManager.getLogger("Antique Atlas: Glimpse");

	@Override
	public void onInitializeClient() {
		LOGGER.info("[Antique Atlas: Glimpse] Initialized.");
	}
}
