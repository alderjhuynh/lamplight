package com.aura.lamplight.apostasy;

import com.aura.lamplight.Lamplight;
import com.aura.lamplight.apostasy.bloodmoon.BloodMoon;
import com.aura.lamplight.apostasy.cataclysm.Cataclysm;
import com.aura.lamplight.apostasy.dialogue.GodDialogue;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Apostasy {
	public static final Logger LOGGER = LoggerFactory.getLogger(Lamplight.MOD_ID + "/apostasy");

	public static Identifier id(String path) {
		return Lamplight.id(path);
	}

	public void onInitialize() {
		NullbloomBlocks.register();
		NullChunkGenerator.register();
		ApostasySounds.register();
		GodDialogue.initialize();
		GodCall.initialize();
		NullArrival.initialize();
		Cataclysm.initialize();
		BloodMoon.initialize();
		LOGGER.info("Registered apostasy");
	}
}
