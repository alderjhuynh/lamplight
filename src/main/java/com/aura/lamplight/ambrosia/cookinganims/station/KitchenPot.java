package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

public interface KitchenPot {
   PotCooking cookinganims$cooking();

   default List<RecipeHolder<CookingPotRecipe>> cookinganims$recipes(Level level) {
      return Platform.INSTANCE.cookingRecipes(level);
   }

   default Optional<RecipeHolder<CookingPotRecipe>> cookinganims$findRecipe(Level level, List<ItemStack> items) {
      return Platform.INSTANCE.findRecipe(level, items);
   }

   static List<RecipeHolder<CookingPotRecipe>> recipes(BlockEntity entity, Level level) {
      KitchenPot pot = of(entity);
      return pot == null ? Platform.INSTANCE.cookingRecipes(level) : pot.cookinganims$recipes(level);
   }

   static Optional<RecipeHolder<CookingPotRecipe>> findRecipe(BlockEntity entity, Level level, List<ItemStack> items) {
      KitchenPot pot = of(entity);
      return pot == null ? Platform.INSTANCE.findRecipe(level, items) : pot.cookinganims$findRecipe(level, items);
   }

   int cookinganims$slots();

   ItemStack cookinganims$getItem(int var1);

   void cookinganims$setItem(int var1, ItemStack var2);

   ItemStack cookinganims$meal();

   boolean cookinganims$isContainerValid(ItemStack var1);

   boolean cookinganims$servesIn(ItemStack var1);

   ItemStack cookinganims$serve(ItemStack var1);

   boolean cookinganims$isHeated();

   ContainerData cookinganims$data();

   void cookinganims$awardRecipes(Player var1);

   boolean cookinganims$isInMenu();

   boolean cookinganims$isOurs();

   ItemStack cookinganims$cooked(CookingPotRecipe var1);

   ItemStack cookinganims$resultOf(CookingPotRecipe var1, RegistryAccess var2);

   ItemStack cookinganims$containerOf(CookingPotRecipe var1, RegistryAccess var2);

   static ItemStack resultOf(BlockEntity entity, CookingPotRecipe recipe, RegistryAccess access) {
      KitchenPot pot = of(entity);
      return pot == null ? RecipeParts.result(recipe) : pot.cookinganims$resultOf(recipe, access);
   }

   static ItemStack containerOf(BlockEntity entity, CookingPotRecipe recipe, RegistryAccess access) {
      KitchenPot pot = of(entity);
      return pot == null ? RecipeParts.container(recipe) : pot.cookinganims$containerOf(recipe, access);
   }

   static List<ItemStack> ingredients(KitchenPot pot) {
      List<ItemStack> items = new ArrayList<>();

      for (int i = 0; i < pot.cookinganims$slots(); i++) {
         items.add(pot.cookinganims$getItem(i));
      }

      return items;
   }

   default int cookinganims$servingsLimit() {
      return Integer.MAX_VALUE;
   }

   default String cookinganims$baseKey() {
      return "";
   }

   int cookinganims$cookTime();

   void cookinganims$setCookTime(int var1);

   int cookinganims$cookTimeTotal();

   default void cookinganims$cookFirst(Identifier recipe) {
   }

   boolean cookinganims$cookOnce(RecipeHolder<CookingPotRecipe> var1);

   void cookinganims$throwOut(ItemStack var1);

   BlockEntity cookinganims$blockEntity();

   static KitchenPot of(BlockEntity entity) {
      return entity instanceof KitchenPot pot ? pot : null;
   }
}
