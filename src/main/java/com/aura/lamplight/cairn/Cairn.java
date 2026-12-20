package com.aura.lamplight.cairn;

import com.aura.lamplight.cairn.ability.PlayerMotion;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Cairn implements ModInitializer {
	public static final String MOD_ID = "lamplight";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		LOGGER.info("What am I even doing with my life...");

		CairnConfig.get();
		Bands.register();
		BandLoot.register();
		BandAssigner.register();
		BandHealthBars.register();
		PlayerMotion.register();
		StructureGridCommand.register();
		LOGGER.info("Cairn initialised");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
