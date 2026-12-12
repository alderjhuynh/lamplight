package com.aura.lamplight.journeyman.gather;

import com.aura.lamplight.journeyman.Journeyman;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class PlantFoods {
	public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, Journeyman.id("journeyman/plant_foods"));

	private PlantFoods() {
	}

	public static boolean isPlantBased(final ItemStack stack) {
		return stack.is(TAG);
	}
}
