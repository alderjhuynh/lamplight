package com.aura.lamplight.ambrosia.cookinganims.delight;

import com.aura.lamplight.ambrosia.block.PotFluid;
import com.aura.lamplight.ambrosia.food.MushroomStewStacking;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public record CookingPotRecipe(com.aura.lamplight.ambrosia.block.CookingPotRecipe source, List<Ingredient> input,
                               ItemStackTemplate result, ItemStackTemplate container) implements Recipe<RecipeInput> {
    public static CookingPotRecipe of(com.aura.lamplight.ambrosia.block.CookingPotRecipe source) {
        ItemStack dish = servingOf(source.result());
        return new CookingPotRecipe(source, source.ingredients().stream().map(item -> Ingredient.of(item)).toList(),
                ItemStackTemplate.fromNonEmptyStack(dish), ItemStackTemplate.fromNonEmptyStack(containerOf(source.result())));
    }

    public static ItemStack containerOf(PotFluid fluid) {
        return new ItemStack(fluid.scoopWith(new ItemStack(Items.BOWL)) != null ? Items.BOWL : Items.GLASS_BOTTLE);
    }

    public static ItemStack servingOf(PotFluid fluid) {
        ItemStack serving = fluid.scoopWith(containerOf(fluid));
        return serving == null ? ItemStack.EMPTY : serving;
    }

    public static ItemStack inPot(ItemStack dish) {
        if (dish.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack held = dish.copy();
        held.set(DataComponents.MAX_STACK_SIZE, MushroomStewStacking.POT_STACK_SIZE);
        return held;
    }

    public static ItemStack outOfPot(ItemStack dish) {
        ItemStack out = dish.copy();
        out.set(DataComponents.MAX_STACK_SIZE, out.getPrototype().getOrDefault(DataComponents.MAX_STACK_SIZE, 1));
        return out;
    }

    public PotFluid base() {
        return this.source.base();
    }

    public int cookTime() {
        return this.source.cookTime();
    }

    @Override
    public boolean matches(RecipeInput in, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput in) {
        return this.result.create();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<? extends Recipe<RecipeInput>> getSerializer() {
        return null;
    }

    @Override
    public RecipeType<? extends Recipe<RecipeInput>> getType() {
        return null;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
