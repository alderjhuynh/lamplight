package com.aura.lamplight.ambrosia;

import com.aura.lamplight.ambrosia.block.ModBlockEntities;
import com.aura.lamplight.ambrosia.block.ModBlocks;
import com.aura.lamplight.ambrosia.block.CookingPotRecipes;
import com.aura.lamplight.ambrosia.block.PotParticles;
import com.aura.lamplight.ambrosia.effect.ModEffects;
import com.aura.lamplight.ambrosia.food.ModFoods;
import com.aura.lamplight.ambrosia.food.MushroomStewStacking;
import com.aura.lamplight.ambrosia.food.VanillaFoodEffects;
import com.aura.lamplight.ambrosia.item.ModCreativeTab;
import com.aura.lamplight.ambrosia.item.ModItems;
import com.aura.lamplight.ambrosia.item.ModLoot;
import com.aura.lamplight.ambrosia.structure.HamletLoot;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Ambrosia implements ModInitializer {
	public static final String MOD_ID = "lamplight";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModEffects.register();
		VanillaFoodEffects.register();
		MushroomStewStacking.register();
		ModBlocks.register();
		ModBlockEntities.register();
		AmbrosiaSounds.register();
		PotParticles.register();
		CookingPotRecipes.initialize();
		ModItems.initialize();
		CookingAnims.init();
		ModCreativeTab.register();
		ModFoods.register();
		ModLoot.register();
		HamletLoot.register();

		LOGGER.info("Ambrosia registered");
	}

	// why do I even try to develop anymore; what's the point?
	// at least this is a hobby and not my work or source of income

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
