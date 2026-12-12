package com.aura.lamplight.journeyman;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Journeyman {
	public static final String MOD_ID = "lamplight";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID + "/journeyman");

	private Journeyman() {
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
