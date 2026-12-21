package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.assembly.AssemblyRecipes;
import com.aura.lamplight.ambrosia.cookinganims.station.BoardLogic;
import com.aura.lamplight.ambrosia.cookinganims.station.ChoppingBlockStation;
import com.aura.lamplight.ambrosia.cookinganims.station.Cutting;
import com.aura.lamplight.ambrosia.cookinganims.station.CuttingBoardStation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.CuttingBoardRecipe;

final class BoardBook implements RecipeBook.Source {
   private static ListTag received = new ListTag();
   private static final String DISHES = "dishes";
   private static final String KNIFE = "knife";
   private static final String TOOLS = "tools";
   private ListTag readFrom;
   private List<RecipeBook.Page> dishes = List.of();
   private List<Ingredient> unlisted = List.of();
   private int version;
   private final boolean stump;

   BoardBook(boolean stump) {
      this.stump = stump;
   }

   @Override
   public List<RecipeBook.Page> pages(StationView view) {
      Level level = view.level();
      List<RecipeBook.Page> pages = new ArrayList<>(this.dishes(view));

      for (CuttingBoardRecipe recipe : Cutting.all(level)) {
         List<ItemStack> results = RecipeParts.results(recipe);
         if (!results.isEmpty() && (!this.stump || !splitHere(level, recipe))) {
            List<Ingredient> ingredients = List.of(RecipeParts.ingredients(recipe).get(0), Cutting.tool(recipe));
            List<ItemStack> foot = results.size() > 1 ? results : List.of();
            pages.add(new RecipeBook.Page(Cutting.id(level, recipe), results.get(0).copy(), ingredients, foot, null, false, toolKind(recipe)));
         }
      }

      if (this.stump) {
         for (Holder<Item> log : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS)) {
            ItemStack planks = ChoppingBlockStation.planks(level, new ItemStack(log));
            if (!planks.isEmpty()) {
               List<Ingredient> takes = List.of(Ingredient.of((ItemLike)log.value()), Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.AXES)));
               pages.add(new RecipeBook.Page(splitKey((Item)log.value()), planks, takes, List.of(), null, false, "tools"));
            }
         }
      }

      return pages;
   }

   private static boolean splitHere(Level level, CuttingBoardRecipe recipe) {
      for (ItemStack input : RecipeParts.items(RecipeParts.ingredients(recipe).get(0))) {
         if (ChoppingBlockStation.splits(level, input)) {
            return true;
         }
      }

      return false;
   }

   private static Identifier splitKey(Item log) {
      Identifier id = BuiltInRegistries.ITEM.getKey(log);
      return CookingAnims.id("split/" + id.getNamespace() + "/" + id.getPath());
   }

   @Override
   public List<RecipeBook.Tab> tabs(StationView view) {
      List<RecipeBook.Tab> tabs = new ArrayList<>();
      tabs.add(new RecipeBook.Tab(null, new ItemStack(Items.COMPASS), Component.translatable("handson_delight.book.tab.all")));
      if (!this.dishes(view).isEmpty()) {
         tabs.add(
            new RecipeBook.Tab(
               "dishes",
               new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("hamburger"))),
               Component.translatable("handson_delight.book.tab.dishes")
            )
         );
      }

      Map<Item, Integer> others = new HashMap<>();
      boolean knife = false;

      for (CuttingBoardRecipe recipe : Cutting.all(view.level())) {
         if (!this.stump || !splitHere(view.level(), recipe)) {
            if (toolKind(recipe).equals("knife")) {
               knife = true;
            } else {
               others.merge(RecipeParts.items(Cutting.tool(recipe))[0].getItem(), 1, Integer::sum);
            }
         }
      }

      if (this.stump) {
         int logs = 0;

         for (Holder<Item> log : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS)) {
            logs += ChoppingBlockStation.splits(view.level(), new ItemStack(log)) ? 1 : 0;
         }

         if (logs > 0) {
            others.merge(Items.IRON_AXE, logs, Integer::sum);
         }
      }

      if (knife) {
         tabs.add(
            new RecipeBook.Tab(
               "knife",
               new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("iron_knife"))),
               Component.translatable("handson_delight.book.tab.knife")
            )
         );
      }

      others.entrySet()
         .stream()
         .max(
            Entry.<Item, Integer>comparingByValue().thenComparing(entry -> BuiltInRegistries.ITEM.getKey(entry.getKey()).toString(), Comparator.reverseOrder())
         )
         .ifPresent(
            most -> tabs.add(new RecipeBook.Tab("tools", new ItemStack((ItemLike)most.getKey()), Component.translatable("handson_delight.book.tab.tools")))
         );
      return tabs;
   }

   @Override
   public String memory() {
      return (this.stump ? ChoppingBlockStation.ID : CuttingBoardStation.ID).toString();
   }

   private static String toolKind(CuttingBoardRecipe recipe) {
      ItemStack knife = new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("iron_knife")));
      Ingredient tool = Cutting.tool(recipe);
      if (tool.test(knife)) {
         return "knife";
      } else {
         return RecipeParts.items(tool).length == 0 ? "knife" : "tools";
      }
   }

   static void received(ListTag book) {
      received = book;
   }

   private List<RecipeBook.Page> dishes(StationView view) {
      if (this.stump) {
         return List.of();
      }

      ListTag book = received;
      if (book != this.readFrom) {
         this.readFrom = book;
         List<RecipeBook.Page> read = new ArrayList<>();
         List<Ingredient> others = new ArrayList<>();

         for (AssemblyRecipes.Assembly dish : AssemblyRecipes.read(book)) {
            if (!dish.inBook()) {
               others.addAll(dish.ingredients());
            } else {
               List<Ingredient> ingredients = new ArrayList<>(dish.ingredients());
               ingredients.add(0, ingredients.remove(dish.base()));
               ItemStack result = dish.result().copy();
               read.add(new RecipeBook.Page(dish.id(), result, ingredients, List.of(), null, false, "dishes"));
            }
         }

         this.dishes = read;
         this.unlisted = List.copyOf(others);
         this.version++;
      }

      return this.dishes;
   }

   int version(StationView view) {
      this.dishes(view);
      return this.version;
   }

   boolean goesIntoADish(StationView view, ItemStack stack) {
      return this.dishes(view).stream().anyMatch(page -> page.ingredients().stream().anyMatch(ingredient -> ingredient.test(stack)))
         || this.unlisted.stream().anyMatch(ingredient -> ingredient.test(stack));
   }

   @Override
   public void picked(StationView view, RecipeBook.Page page) {
      CompoundTag pick = new CompoundTag();
      if (this.dishes(view).stream().anyMatch(dish -> dish.key().equals(page.key()))) {
         pick.putString("dish", page.key().toString());
      } else {
         if (!Cutting.all(view.level()).stream().anyMatch(recipe -> page.key().equals(Cutting.id(view.level(), recipe)))) {
            return;
         }

         pick.putString("cut", page.key().toString());
      }

      pick.putBoolean("all", Minecraft.getInstance().hasShiftDown());
      view.sendAction("pick", pick);
   }

   @Override
   public Object current(StationView view) {
      String dish = view.state().data().getStringOr("dish", "");
      if (!dish.isEmpty()) {
         for (RecipeBook.Page page : this.dishes(view)) {
            if (BuiltInRegistries.ITEM.getKey(page.dish().getItem()).toString().equals(dish)) {
               return page.key();
            }
         }
      }

      ItemStack onBoard = view.state().getItem(CuttingBoardStation.BOARD_SLOT);
      return this.stump && ChoppingBlockStation.splits(view.level(), onBoard)
         ? splitKey(onBoard.getItem())
         : Cutting.recipesFor(view.level(), onBoard, chosenCut(view)).stream().findFirst().map(recipe -> Cutting.id(view.level(), recipe)).orElse(null);
   }

   static Identifier chosenCut(StationView view) {
      String cut = view.state().data().getStringOr("cut", "");
      return cut.isEmpty() ? null : Identifier.tryParse(cut);
   }

   @Override
   public List<ItemStack> inStation(StationView view) {
      List<ItemStack> there = new ArrayList<>(BoardLogic.layers(view.state()));
      there.add(view.state().getItem(CuttingBoardStation.BOARD_SLOT));
      return there;
   }
}
