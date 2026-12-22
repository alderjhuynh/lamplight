package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.cookinganims.CookingTimes;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.station.CookingPotStation;
import com.aura.lamplight.ambrosia.cookinganims.station.KitchenPot;
import com.aura.lamplight.ambrosia.cookinganims.station.PotLogic;
import com.aura.lamplight.ambrosia.cookinganims.station.ScrollPot;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

final class PotBook implements RecipeBook.Source {
   private static final String OWN = "own";
   private static final String FARMERS_DELIGHT = "lamplight";
   private final int slots;

   PotBook(int slots) {
      this.slots = slots;
   }

   @Override
   public List<RecipeBook.Page> pages(StationView view) {
      Level level = view.level();
      BlockEntity pot = level.getBlockEntity(view.pos());
      List<RecipeBook.Page> pages = new ArrayList<>();
      ScrollPot scrolls = ScrollPot.of(pot);

      for (RecipeHolder<CookingPotRecipe> holder : KitchenPot.recipes(pot, level)) {
         CookingPotRecipe recipe = (CookingPotRecipe)holder.value();
         if (!PotLogic.takesAnything(recipe)) {
            List<Ingredient> ingredients = RecipeParts.ingredients(recipe).stream().filter(ingredient -> !ingredient.isEmpty()).toList();
            if (ingredients.size() <= this.slots) {
               Identifier school = scrolls == null ? null : scrolls.cookinganims$schoolFor(recipe);
               if (school != null) {
                  ingredients = new ArrayList<>(ingredients);
                  ingredients.add(scrolls.cookinganims$scrollIngredient(school));
               }

               List<ItemStack> foot = new ArrayList<>();
               ItemStack container = KitchenPot.containerOf(pot, recipe, level.registryAccess());
               if (!container.isEmpty()) {
                  foot.add(container);
               }

               foot.add(new ItemStack(Items.CLOCK));
               Component seconds = Component.translatable(
                  "handson_delight.book.seconds", new Object[]{Math.round(recipe.cookTime() * CookingTimes.cookingPot() / 20.0F / PotLogic.speed(1))}
               );
               String kind = scrolls == null ? null : (scrolls.cookinganims$isOwnRecipe(recipe) ? "own" : "lamplight");
               pages.add(
                  new RecipeBook.Page(
                     holder.id().identifier(), KitchenPot.resultOf(pot, recipe, level.registryAccess()), ingredients, foot, seconds, true, kind
                  )
               );
            }
         }
      }

      return pages;
   }

   @Override
   public void picked(StationView view, RecipeBook.Page page) {
      CompoundTag fill = new CompoundTag();
      fill.putString("dish", page.key().toString());
      fill.putBoolean("all", Minecraft.getInstance().hasShiftDown());
      view.sendAction("fill", fill);
   }

   @Override
   public List<RecipeBook.Tab> tabs(StationView view) {
      if (ScrollPot.of(view.level().getBlockEntity(view.pos())) == null) {
         return List.of();
      }

      return List.of();
   }

   @Override
   public String memory() {
      return "alchemist_pot";
   }

   @Override
   public List<ItemStack> inStation(StationView view) {
      return ScrollPot.of(view.level().getBlockEntity(view.pos())) == null
         ? List.of(view.state().getItems("ingredients"))
         : Stream.concat(Stream.of(view.state().getItems("ingredients")), Stream.of(view.state().getItem(CookingPotStation.SCROLL_SLOT))).toList();
   }

   @Override
   public Object current(StationView view) {
      Level level = view.level();
      List<ItemStack> food = this.inStation(view);
      Optional<RecipeHolder<CookingPotRecipe>> cooking = KitchenPot.findRecipe(level.getBlockEntity(view.pos()), level, food);
      ScrollPot scrolls = ScrollPot.of(level.getBlockEntity(view.pos()));
      if (cooking.isEmpty() && scrolls != null) {
         cooking = scrolls.cookinganims$waiting(level, food);
      }

      if (cooking.isPresent()) {
         return cooking.get().id();
      }

      ItemStack meal = view.state().getItem(CookingPotStation.MEAL_SLOT);
      return meal.isEmpty()
         ? null
         : KitchenPot.recipes(level.getBlockEntity(view.pos()), level)
            .stream()
            .filter(
               recipe -> KitchenPot.resultOf(level.getBlockEntity(view.pos()), (CookingPotRecipe)recipe.value(), level.registryAccess()).is(meal.getItem())
            )
            .map(RecipeHolder::id)
            .findFirst()
            .orElse(null);
   }
}
