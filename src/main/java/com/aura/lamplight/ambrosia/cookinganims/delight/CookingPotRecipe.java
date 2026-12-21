package com.aura.lamplight.ambrosia.cookinganims.delight;

import java.util.List;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;

public interface CookingPotRecipe extends Recipe<RecipeInput> {
    List<Ingredient> input();

    ItemStackTemplate result();

    ItemStackTemplate container();
}
