package com.aura.lamplight.ambrosia.cookinganims;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public final class Cookable {
   private Cookable() {
   }

   public static boolean ingredient(Ingredient ingredient) {
      if (ingredient == RecipeParts.NOTHING) {
         return true;
      }

      for (ItemStack stack : RecipeParts.items(ingredient)) {
         if (!stack.isEmpty() && !stack.is(Items.BARRIER)) {
            return true;
         }
      }

      return false;
   }

   public static boolean all(List<Ingredient> ingredients) {
      for (Ingredient ingredient : ingredients) {
         if (!ingredient(ingredient)) {
            return false;
         }
      }

      return true;
   }
}
