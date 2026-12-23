package com.aura.lamplight.picturesque;

import com.aura.lamplight.picturesque.tpcam.TpcamServer;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Picturesque implements ModInitializer {
	public static final String MOD_ID = "lamplight";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PicturesqueSounds.init();
		HeldLight.register();
		TpcamServer.register();
		LOGGER.info("Picturesque gouache grade loaded.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
