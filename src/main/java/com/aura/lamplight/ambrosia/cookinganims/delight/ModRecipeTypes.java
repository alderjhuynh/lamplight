package com.aura.lamplight.ambrosia.cookinganims.delight;

import com.aura.lamplight.ambrosia.Ambrosia;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeType;

public final class ModRecipeTypes {
    public static final RecipeType<CuttingBoardRecipe> CUTTING = new RecipeType<>() {
        @Override
        public String toString() {
            return "lamplight:cutting";
        }
    };

    private ModRecipeTypes() {}

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_TYPE, Ambrosia.id("cutting"), CUTTING);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Ambrosia.id("cutting"), CuttingBoardRecipe.SERIALIZER);
    }
}
