package me.pajic.retrorama;

import me.pajic.retrorama.core.RetroramaManager;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Retrorama {

	public static final String MOD_ID = /*$ mod_id*/ "retrorama";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static void init() {
		RetroramaManager.init();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static void debugLog(String message, Object... args) {
		LOGGER.debug(message, args);
	}
}
