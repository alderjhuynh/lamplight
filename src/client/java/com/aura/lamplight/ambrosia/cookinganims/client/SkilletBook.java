package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.cookinganims.CookingTimes;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletCooking;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletStation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlock;

final class SkilletBook implements RecipeBook.Source {
   @Override
   public List<RecipeBook.Page> pages(StationView view) {
      Level level = view.level();
      List<RecipeBook.Page> pages = new ArrayList<>();

      for (RecipeHolder<CampfireCookingRecipe> holder : KitchenRecipes.all(level, RecipeType.CAMPFIRE_COOKING)) {
         CampfireCookingRecipe recipe = (CampfireCookingRecipe)holder.value();
         ItemStack dish = RecipeParts.result(recipe);
         if (!dish.isEmpty() && !RecipeParts.ingredients(recipe).isEmpty()) {
            int skillet = SkilletBlock.getSkilletCookingTime(recipe.cookingTime(), 0);
            int ticks = 2 * SkilletCooking.sideTicks(skillet, 1, CookingTimes.skillet());
            Component seconds = Component.translatable("handson_delight.book.seconds", new Object[]{Math.round(ticks / 20.0F)});
            pages.add(
               new RecipeBook.Page(
                  holder.id().identifier(), dish.copy(), List.of(RecipeParts.ingredients(recipe).get(0)), List.of(new ItemStack(Items.CLOCK)), seconds, false
               )
            );
         }
      }

      return pages;
   }

   @Override
   public List<ItemStack> inStation(StationView view) {
      return List.of(view.state().getItem(SkilletStation.PAN_SLOT));
   }

   @Override
   public Object current(StationView view) {
      net.minecraft.world.item.crafting.SingleRecipeInput input =
         new net.minecraft.world.item.crafting.SingleRecipeInput(view.state().getItem(SkilletStation.PAN_SLOT).copyWithCount(1));
      return com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes.find(view.level(), net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING, input)
         .map(holder -> holder.id().identifier())
         .orElse(null);
   }
}
