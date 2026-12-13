package com.aura.lamplight.harbinger;

import com.aura.lamplight.harbinger.boss.HarbingerBosses;
import com.aura.lamplight.harbinger.omen.BossOmenData;
import com.aura.lamplight.harbinger.omen.BossOmenHandler;
import com.aura.lamplight.harbinger.omen.HarbingerEffects;
import com.aura.lamplight.harbinger.registry.HarbingerEntities;
import com.aura.lamplight.harbinger.registry.HarbingerParticles;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Harbinger implements ModInitializer {
	public static final String MOD_ID = "lamplight";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		HarbingerParticles.init();
		HarbingerEffects.init();
		HarbingerEntities.init();
		HarbingerBosses.bootstrap();
		BossOmenData.init();
		BossOmenHandler.init();

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> {
			output.accept(HarbingerEntities.SANDWORM_SPAWN_EGG);
		});

		LOGGER.info("Harbinger init");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
