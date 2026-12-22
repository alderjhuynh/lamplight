package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

public final class PotRecipes {
   private PotRecipes() {
   }

   public static List<Ingredient> ingredients(CookingPotRecipe recipe) {
      return RecipeParts.ingredients(recipe).stream().filter(ingredient -> !RecipeParts.isGap(ingredient)).toList();
   }

   public static List<ItemStack> kinds(KitchenPot pot) {
      List<ItemStack> kinds = new ArrayList<>();

      for (int i = 0; i < pot.cookinganims$slots(); i++) {
         add(kinds, pot.cookinganims$getItem(i));
      }

      return kinds;
   }

   public static void add(List<ItemStack> kinds, ItemStack stack) {
      StationRecipes.add(kinds, stack);
   }

   public static int[] parts(List<Ingredient> ingredients, List<ItemStack> kinds) {
      return StationRecipes.parts(ingredients, kinds);
   }

   public static int servings(List<ItemStack> kinds, int[] parts) {
      return StationRecipes.servings(kinds, parts);
   }

   public static boolean fits(List<ItemStack> kinds, int[] parts) {
      return StationRecipes.fits(kinds, parts);
   }

   public static int kept(List<ItemStack> kinds, int[] parts) {
      return StationRecipes.kept(kinds, parts);
   }

   public static List<StationRecipes.Candidate<RecipeHolder<CookingPotRecipe>>> candidates(List<RecipeHolder<CookingPotRecipe>> recipes) {
      return StationRecipes.candidates(recipes, holder -> holder.id().identifier(), holder -> ingredients((CookingPotRecipe)holder.value()));
   }

   public static PotRecipes.Choice choose(
      List<RecipeHolder<CookingPotRecipe>> recipes, List<ItemStack> kinds, int slots, Identifier wanted, Identifier found, boolean overflow
   ) {
      StationRecipes.Choice<RecipeHolder<CookingPotRecipe>> choice = StationRecipes.choose(candidates(recipes), kinds, slots, wanted, found, overflow);
      return choice == null ? null : new PotRecipes.Choice(choice.candidate().recipe(), choice.parts(), choice.fits());
   }

   public record Choice(RecipeHolder<CookingPotRecipe> recipe, int[] parts, boolean fits) {
   }
}
