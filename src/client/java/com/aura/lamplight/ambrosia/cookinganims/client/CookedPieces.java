package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.Floater;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import com.aura.lamplight.ambrosia.cookinganims.KitchenTags;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

final class CookedPieces {
   private static final float BIG = 1.65F;
   private static final float SMALL = 1.2F;
   private static final float HERB = 1.3F;
   private static final float FAT = 0.75F;
   private static final int EGG_WHITE = 16052710;
   private static final int EGG_YOLK = 15909424;
   private static final int GRAINS = 3;
   private static final float GRAIN = 0.75F;
   private static final TagKey<Item> PASTA = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "foods/pasta"));
   private static final float FAT_LIGHT = 0.55F;
   private static final int PIECES_PER_DROP = 2;

   private CookedPieces() {
   }

   static List<Floater> of(Level level, ItemStack meal, int broth) {
      List<Floater> pieces = new ArrayList<>();

      for (Item item : ingredients(level, meal)) {
         cut(new ItemStack(item), pieces);
      }

      int food = pieces.size();
      int fat = FoodColors.lighter(broth, 0.55F);

      for (int i = 0; i < food / 2; i++) {
         pieces.add(i * 3 + 2, new Floater(Floater.DROP, fat, 0.75F, false));
      }

      return pieces;
   }

   private static Set<Item> ingredients(Level level, ItemStack meal) {
      Set<Item> found = new LinkedHashSet<>();

      for (RecipeHolder<CookingPotRecipe> holder : Platform.INSTANCE.cookingRecipes(level)) {
         CookingPotRecipe recipe = (CookingPotRecipe)holder.value();
         if (RecipeParts.result(recipe).is(meal.getItem())) {
            for (Ingredient ingredient : RecipeParts.ingredients(recipe)) {
               ItemStack[] choices = RecipeParts.items(ingredient);
               if (choices.length > 0 && !RecipeParts.hasRemainder(choices[0].getItem()) && !leavesNoPieces(choices[0])) {
                  found.add(cooked(level, choices[0]).getItem());
               }
            }
            break;
         }
      }

      return found;
   }

   private static boolean leavesNoPieces(ItemStack stack) {
      return KitchenLooks.isPoured(stack) || KitchenTags.is(stack, KitchenTags.DISSOLVES) || KitchenTags.is(stack, KitchenTags.STRAINED);
   }

   private static ItemStack cooked(Level level, ItemStack raw) {
      return KitchenRecipes.find(level, RecipeType.SMELTING, new SingleRecipeInput(raw))
         .map(recipe -> RecipeParts.result(recipe.value()))
         .filter(stack -> stack.has(DataComponents.FOOD))
         .orElse(raw);
   }

   private static void cut(ItemStack food, List<Floater> pieces) {
      if (KitchenLooks.isCracked(food)) {
         pieces.add(new Floater(Floater.SHRED, 16052710, 1.3F));
         pieces.add(new Floater(Floater.NUGGET, 15909424, 1.2F));
      } else {
         int color = FoodColors.main(food);
         if (!KitchenTags.is(food, KitchenTags.GRAINS)) {
            if (KitchenTags.is(food, PASTA)) {
               pieces.add(new Floater(Floater.SHRED, color, 1.3F));
               pieces.add(new Floater(Floater.SHRED, color, 1.3F));
            } else {
               if (food.is(ItemTags.MEAT)) {
                  pieces.add(new Floater(Floater.CHUNK, color, 1.65F));
                  pieces.add(new Floater(Floater.NUGGET, color, 1.2F));
               } else if (FoodColors.isGreen(color)) {
                  pieces.add(new Floater(Floater.LEAF, color, 1.3F));
                  pieces.add(new Floater(Floater.SHRED, color, 1.3F));
               } else {
                  pieces.add(new Floater(Floater.COIN, color, 1.4849999F));
                  pieces.add(new Floater(Floater.NUGGET, color, 1.2F));
               }
            }
         } else {
            for (int i = 0; i < 3; i++) {
               pieces.add(new Floater(Floater.NUGGET, color, 0.75F));
            }
         }
      }
   }
}
