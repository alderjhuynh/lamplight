package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import com.aura.lamplight.ambrosia.cookinganims.KitchenTags;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.assembly.AssemblyRecipes;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CakeBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.PieBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;
import com.aura.lamplight.ambrosia.cookinganims.delight.CuttingBoardRecipe;

public final class Cutting {
   public static final int MOST_MARKS = 3;
   private static final int STRIPS = 3;
   private static final Map<Object, Cutting.Cached> CACHE = new WeakHashMap<>();

   private Cutting() {
   }

   public static List<CuttingBoardRecipe> everything(Level level) {
      return cached(level).everything();
   }

   public static List<CuttingBoardRecipe> all(Level level) {
      return cached(level).ordered();
   }

   private static Cutting.Cached cached(Level level) {
      return cached(KitchenRecipes.source(level), KitchenRecipes.byName(level), level);
   }

   private static Cutting.Cached cached(Object source, Map<Identifier, RecipeHolder<?>> recipes, Level level) {
      synchronized (CACHE) {
         Cutting.Cached cached = CACHE.get(source);
         if (cached == null || cached.from() != recipes) {
            List<CuttingBoardRecipe> everything = new ArrayList<>();
            Map<CuttingBoardRecipe, Identifier> ids = new IdentityHashMap<>();
            RecipeType<?> cuttingType = FarmersDelightContent.CUTTING.get();

            for (RecipeHolder<?> holder : recipes.values()) {
               if (holder.value().getType() == cuttingType && holder.value() instanceof CuttingBoardRecipe cutting && !cutting.getInput().isEmpty()) {
                  everything.add(cutting);
                  ids.put(cutting, holder.id().identifier());
               }
            }

            everything.sort(Comparator.comparing(ids::get));
            List<CookingPotRecipe> pot = Platform.INSTANCE.cookingRecipes(level).stream().<CookingPotRecipe>map(RecipeHolder::value).toList();
            List<CuttingBoardRecipe> ordered = new ArrayList<>(everything.stream().filter(recipe -> isCooking(recipe, pot)).toList());
            everything.stream().filter(recipe -> !ordered.contains(recipe)).forEach(ordered::add);
            cached = new Cutting.Cached(recipes, List.copyOf(everything), List.copyOf(ordered), ids);
            CACHE.put(source, cached);
         }

         return cached;
      }
   }

   public static boolean isCooking(CuttingBoardRecipe recipe, List<CookingPotRecipe> pot) {
      for (ItemStack input : RecipeParts.items(RecipeParts.ingredients(recipe).get(0))) {
         if (input.has(DataComponents.FOOD)) {
            return true;
         }
      }

      List<ItemStack> results = RecipeParts.results(recipe);

      for (ItemStack result : results) {
         if (result.has(DataComponents.FOOD) || pot.stream().anyMatch(cooking -> RecipeParts.ingredients(cooking).stream().anyMatch(in -> in.test(result)))) {
            return true;
         }
      }

      ItemStack knife = new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("iron_knife")));
      return !results.isEmpty()
         && tool(recipe).test(knife)
         && results.stream()
            .allMatch(result -> pot.stream().map(RecipeParts::container).anyMatch(container -> !container.isEmpty() && container.is(result.getItem())));
   }

   public static Identifier id(Level level, CuttingBoardRecipe recipe) {
      return cached(level).ids().get(recipe);
   }

   public static List<CuttingBoardRecipe> recipesFor(Level level, ItemStack item) {
      return recipesFor(all(level), item);
   }

   public static List<CuttingBoardRecipe> recipesFor(Level level, ItemStack item, Identifier chosen) {
      Cutting.Cached cached = cached(level);
      return chosenFirst(cached, recipesFor(cached.ordered(), item), chosen);
   }

   private static List<CuttingBoardRecipe> chosenFirst(Cutting.Cached cached, List<CuttingBoardRecipe> found, Identifier chosen) {
      if (chosen != null) {
         for (int i = 1; i < found.size(); i++) {
            if (chosen.equals(cached.ids().get(found.get(i)))) {
               found.add(0, found.remove(i));
               break;
            }
         }
      }

      return found;
   }

   private static List<CuttingBoardRecipe> recipesFor(List<CuttingBoardRecipe> all, ItemStack item) {
      List<CuttingBoardRecipe> found = new ArrayList<>();
      if (!item.isEmpty()) {
         all.stream().filter(recipe -> RecipeParts.ingredients(recipe).get(0).test(item)).forEach(found::add);
      }

      return found;
   }

   public static Cutting.Plan plan(Level level, ItemStack item) {
      return plan(KitchenRecipes.source(level), KitchenRecipes.byName(level), level, item, null);
   }

   public static Cutting.Plan plan(Level level, ItemStack item, Identifier chosen) {
      return plan(KitchenRecipes.source(level), KitchenRecipes.byName(level), level, item, chosen);
   }

   public static Cutting.Plan plan(Object source, Map<Identifier, RecipeHolder<?>> recipes, Level level, ItemStack item) {
      return plan(source, recipes, level, item, null);
   }

   private static Cutting.Plan plan(Object source, Map<Identifier, RecipeHolder<?>> recipes, Level level, ItemStack item, Identifier chosen) {
      Cutting.Style style = !item.is(KitchenTags.CUT_IN_WEDGES) && !isRound(item)
         ? (item.is(KitchenTags.CUT_IN_STRIPS) ? Cutting.Style.STRIPS : (item.is(KitchenTags.SLICED_STRAIGHT) ? Cutting.Style.STRAIGHT : Cutting.Style.ACROSS))
         : Cutting.Style.WEDGES;
      if (style == Cutting.Style.STRIPS) {
         return new Cutting.Plan(3, style);
      }

      Cutting.Cached cached = cached(source, recipes, level);
      int pieces = chosenFirst(cached, recipesFor(cached.ordered(), item), chosen).stream().findFirst().map(Cutting::pieces).orElse(2);
      int marks = style == Cutting.Style.WEDGES ? (pieces + 1) / 2 : pieces - 1;
      return new Cutting.Plan(Clamp.clamp(marks, 1, 3), style);
   }

   private static boolean isRound(ItemStack item) {
      return item.getItem() instanceof BlockItem block && (block.getBlock() instanceof PieBlock || block.getBlock() instanceof CakeBlock);
   }

   static int pieces(CuttingBoardRecipe recipe) {
      List<ItemStack> results = RecipeParts.results(recipe);
      return results.isEmpty() ? 2 : results.get(0).getCount() + results.size() - 1;
   }

   public static int toolSlot(Level level, ItemStack item, Inventory inventory) {
      return toolSlot(level, item, inventory, null);
   }

   public static int toolSlot(Level level, ItemStack item, Inventory inventory, Identifier chosen) {
      List<CuttingBoardRecipe> recipes = recipesFor(level, item, chosen);
      if (!recipes.isEmpty() && chosen != null && chosen.equals(id(level, recipes.get(0)))) {
         int slot = toolSlot(List.of(recipes.get(0)), inventory);
         if (slot >= 0) {
            return slot;
         }
      }

      return toolSlot(recipes, inventory);
   }

   private static int toolSlot(List<CuttingBoardRecipe> recipes, Inventory inventory) {
      if (findWith(recipes, inventory.getSelectedItem()).isPresent()) {
         return inventory.getSelectedSlot();
      }

      if (findWith(recipes, inventory.getItem(40)).isPresent()) {
         return 40;
      }

      for (int slot = 0; slot < 36; slot++) {
         if (findWith(recipes, inventory.getItem(slot)).isPresent()) {
            return slot;
         }
      }

      return -1;
   }

   public static boolean canStick(ItemStack item) {
      return item.has(DataComponents.TOOL) || item.getItem() instanceof TridentItem || item.getItem() instanceof ShearsItem;
   }

   public static boolean isTool(Level level, ItemStack item) {
      return !item.isEmpty() && everything(level).stream().anyMatch(recipe -> tool(recipe).test(item));
   }

   public static boolean isTool(Level level, ItemStack item, ItemStack onBoard, List<AssemblyRecipes.Assembly> dishes) {
      if (!isTool(level, item)) {
         return false;
      } else {
         return findWith(level, onBoard, item).isPresent()
            ? true
            : dishes.stream().noneMatch(dish -> dish.ingredients().stream().anyMatch(ingredient -> ingredient.test(item))) && recipesFor(level, item).isEmpty();
      }
   }

   public static Ingredient tool(CuttingBoardRecipe recipe) {
      return Platform.INSTANCE.unwrap(recipe.getTool());
   }

   public static Optional<CuttingBoardRecipe> findWith(Level level, ItemStack item, ItemStack tool) {
      return findWith(level, item, tool, null);
   }

   public static Optional<CuttingBoardRecipe> findWith(Level level, ItemStack item, ItemStack tool, Identifier chosen) {
      return tool.isEmpty() ? Optional.empty() : findWith(recipesFor(level, item, chosen), tool);
   }

   public static Optional<CuttingBoardRecipe> findWith(List<CuttingBoardRecipe> recipes, ItemStack tool) {
      return tool.isEmpty() ? Optional.empty() : recipes.stream().filter(recipe -> tool(recipe).test(tool)).findFirst();
   }

   private record Cached(Map<?, ?> from, List<CuttingBoardRecipe> everything, List<CuttingBoardRecipe> ordered, Map<CuttingBoardRecipe, Identifier> ids) {
   }

   public record Plan(int marks, Cutting.Style style) {
   }

   public enum Style {
      ACROSS,
      STRAIGHT,
      WEDGES,
      STRIPS;
   }
}
