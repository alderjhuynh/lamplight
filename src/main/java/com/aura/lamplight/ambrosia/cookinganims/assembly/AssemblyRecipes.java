package com.aura.lamplight.ambrosia.cookinganims.assembly;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import com.aura.lamplight.ambrosia.cookinganims.KitchenTags;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.mixin.ambrosia.cookinganims.RecipeManagerAccessor;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.FeastBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.PieBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.CuttingBoardRecipe;

public final class AssemblyRecipes {
   public static final TagKey<Item> ASSEMBLED = TagKey.create(Registries.ITEM, CookingAnims.id("assembled"));
   public static final TagKey<Item> NOT_ASSEMBLED = TagKey.create(Registries.ITEM, CookingAnims.id("not_assembled"));
   public static final TagKey<Item> WORKSHOP = TagKey.create(Registries.ITEM, CookingAnims.id("workshop"));
   private static final String DOUGH = FarmersDelightContent.id("dough").toString();
   private static final String SHAPELESS = "minecraft:crafting_shapeless";
   private static final String SHAPED = "minecraft:crafting_shaped";
   private static final int GRID = 3;
   private static volatile List<AssemblyRecipes.Assembly> candidates = List.of();
   private static volatile Set<Identifier> collected = Set.of();
   private static volatile WeakReference<RecipeManager> server = new WeakReference<>(null);
   private static volatile Provider serverRegistries;
   private static volatile AssemblyRecipes.Chosen chosen;
   private static volatile AssemblyRecipes.Pending pending;
   private static final ThreadLocal<CraftingInput> PLAYERS_GRID = new ThreadLocal<>();
   private static volatile Set<Item> wholeFoodItems;
   private static volatile List<CuttingBoardRecipe> cutting = List.of();

   private AssemblyRecipes() {
   }

   public static List<AssemblyRecipes.Assembly> candidates() {
      readPending();
      return candidates;
   }

   public static List<AssemblyRecipes.Assembly> all() {
      return chosen().all();
   }

   public static ListTag book() {
      return chosen().book();
   }

   public static boolean isMadeOnTheBoard(Identifier id) {
      return chosen().ids().contains(id);
   }

   public static void lookingUp(Player player, CraftingInput grid) {
      PLAYERS_GRID.set(leavesDishes(player) ? grid : null);
   }

   public static Optional<RecipeHolder<CraftingRecipe>> lookedUp(Optional<RecipeHolder<CraftingRecipe>> found, ServerLevel level) {
      CraftingInput grid = PLAYERS_GRID.get();

      try {
         return grid != null && found.isPresent() && notInThisGrid(found.get().id(), grid)
            ? firstInThisGrid(level.recipeAccess(), RecipeType.CRAFTING, grid, level)
            : found;
      } finally {
         PLAYERS_GRID.remove();
      }
   }

   public static boolean notInThisGrid(ResourceKey<Recipe<?>> id, RecipeInput input) {
      return input == PLAYERS_GRID.get() && isMadeOnTheBoard(id.identifier());
   }

   public static <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> firstInThisGrid(
      RecipeManager manager, RecipeType<T> type, I input, Level level
   ) {
      return ((RecipeManagerAccessor)manager)
         .cookinganims$recipes()
         .getRecipesFor(type, input, level)
         .filter(recipe -> !notInThisGrid(recipe.id(), input))
         .findFirst();
   }

   public static Optional<NonNullList<ItemStack>> leftInTheGrid(Player player, CraftingInput grid, ServerLevel level) {
      if (!leavesDishes(player)) {
         return Optional.empty();
      }

      RecipeManager manager = level.recipeAccess();
      PLAYERS_GRID.set(grid);

      Optional<RecipeHolder<CraftingRecipe>> made;
      try {
         made = manager.getRecipeFor(RecipeType.CRAFTING, grid, level);
      } finally {
         PLAYERS_GRID.remove();
      }

      return made.or(() -> manager.getRecipeFor(RecipeType.CRAFTING, grid, level)).map(recipe -> ((CraftingRecipe)recipe.value()).getRemainingItems(grid));
   }

   private static boolean leavesDishes(Player player) {
      return CookingAnimsConfig.removeCraftingRecipes() && !(player instanceof ServerPlayer server && !Platform.INSTANCE.hasBoard(server));
   }

   private static AssemblyRecipes.Chosen chosen() {
      readPending();
      AssemblyRecipes.Chosen now = chosen;
      if (now == null) {
         synchronized (AssemblyRecipes.class) {
            now = chosen;
            if (now == null) {
               now = choose(current());
               chosen = now;
            }
         }
      }

      return now;
   }

   private static List<AssemblyRecipes.Assembly> current() {
      RecipeManager manager = server.get();
      Map<Identifier, RecipeHolder<?>> recipes = manager == null ? Map.of() : KitchenRecipes.byName(manager);
      cutting = recipes.values()
         .stream()
         .<Recipe>map(RecipeHolder::value)
         .filter(CuttingBoardRecipe.class::isInstance)
         .map(CuttingBoardRecipe.class::cast)
         .toList();
      List<AssemblyRecipes.Assembly> from = new ArrayList<>();

      for (AssemblyRecipes.Assembly candidate : candidates) {
         try {
            asLoaded(Optional.of(candidate), recipes.get(candidate.id()), serverRegistries).ifPresent(from::add);
         } catch (RuntimeException broken) {
            CookingAnims.LOGGER.warn("Could not read the recipe {} for the cutting board", candidate.id(), broken);
         }
      }

      from.addAll(tagged(recipes.values()));
      return from;
   }

   public static void tagsChanged() {
      chosen = null;
   }

   private static AssemblyRecipes.Chosen choose(List<AssemblyRecipes.Assembly> from) {
      List<AssemblyRecipes.Assembly> all = new ArrayList<>();
      ListTag book = new ListTag();
      Set<Identifier> ids = new HashSet<>();
      List<Identifier> mealIngredients = ModestMeals.ingredients();
      List<AssemblyRecipes.Assembly> meals = ModestMeals.dishes(mealIngredients);
      if (!meals.isEmpty()) {
         book.add(ModestMeals.entry(mealIngredients));
         ModestMeals.recipeId().ifPresent(ids::add);
      }

      for (AssemblyRecipes.Assembly meal : meals) {
         if (!meal.result().is(NOT_ASSEMBLED)) {
            keep(meal, all, book);
         }
      }

      for (AssemblyRecipes.Assembly assembly : from) {
         ItemStack result = assembly.result();
         boolean taken = result.is(ASSEMBLED)
            || !result.is(NOT_ASSEMBLED) && !usesWorkshop(assembly.ingredients()) && (isDishResult(result) || isCutIntoFood(result) || isDrinkOfFood(assembly));
         if (taken) {
            keep(assembly, all, book);
         }
      }

      all.forEach(assemblyx -> ids.add(assemblyx.id()));
      return new AssemblyRecipes.Chosen(List.copyOf(all), Set.copyOf(ids), book);
   }

   private static void keep(AssemblyRecipes.Assembly assembly, List<AssemblyRecipes.Assembly> all, ListTag book) {
      all.add(assembly);
      CompoundTag entry = new CompoundTag();
      entry.putString("id", assembly.id().toString());
      entry.putString("json", assembly.json().toString());
      book.add(entry);
   }

   public static boolean isDishResult(ItemStack result) {
      if (result.has(DataComponents.FOOD)) {
         return true;
      } else if (result.getItem() instanceof BlockItem item && isWholeFood(item.getBlock())) {
         return true;
      } else {
         Set<Item> placed = wholeFoodItems;
         if (placed == null) {
            placed = BuiltInRegistries.BLOCK.stream().filter(AssemblyRecipes::isWholeFood).<Item>map(Block::asItem).collect(Collectors.toSet());
            wholeFoodItems = placed;
         }

         return placed.contains(result.getItem());
      }
   }

   public static boolean isCutIntoFood(ItemStack result) {
      readPending();

      for (CuttingBoardRecipe recipe : cutting) {
         if (!RecipeParts.ingredients(recipe).isEmpty()
            && RecipeParts.ingredients(recipe).get(0).test(result)
            && RecipeParts.results(recipe).stream().anyMatch(item -> item.has(DataComponents.FOOD))) {
            return true;
         }
      }

      return false;
   }

   public static boolean usesWorkshop(List<Ingredient> ingredients) {
      return ingredients.stream()
         .anyMatch(ingredient -> RecipeParts.items(ingredient).length > 0 && Arrays.stream(RecipeParts.items(ingredient)).allMatch(item -> item.is(WORKSHOP)));
   }

   private static boolean isDrinkOfFood(AssemblyRecipes.Assembly assembly) {
      return assembly.result().getUseAnimation() == ItemUseAnimation.DRINK
         && assembly.ingredients()
            .stream()
            .anyMatch(ingredient -> Arrays.stream(RecipeParts.items(ingredient)).anyMatch(item -> item.has(DataComponents.FOOD)));
   }

   private static boolean isWholeFood(Block block) {
      return block instanceof FeastBlock || block instanceof PieBlock || block instanceof CakeBlock;
   }

   public static List<AssemblyRecipes.Assembly> read(ListTag list) {
      Provider registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
      List<AssemblyRecipes.Assembly> read = new ArrayList<>();
      JsonArray any = null;

      for (int i = 0; i < list.size() && any == null; i++) {
         List<Identifier> items = ModestMeals.read(list.getCompoundOrEmpty(i));
         any = items == null ? null : ModestMeals.choices(items);
      }

      for (int i = 0; i < list.size(); i++) {
         CompoundTag entry = list.getCompoundOrEmpty(i);
         if (ModestMeals.read(entry) == null) {
            Identifier id = Identifier.tryParse(entry.getStringOr("id", ""));

            try {
               JsonObject json = JsonParser.parseString(entry.getStringOr("json", "")).getAsJsonObject();
               if (id != null) {
                  parse(id, json, any, registries).ifPresent(read::add);
               }
            } catch (RuntimeException broken) {
               CookingAnims.LOGGER.warn("Could not read the board's recipe {}", id, broken);
            }
         }
      }

      return read;
   }

   public static void load(RecipeManager manager, Provider registries) {
      synchronized (AssemblyRecipes.class) {
         pending = new AssemblyRecipes.Pending(new WeakReference<>(manager), registries);
         chosen = null;
      }
   }

   private static void readPending() {
      if (pending != null) {
         synchronized (AssemblyRecipes.class) {
            AssemblyRecipes.Pending now = pending;
            if (now != null) {
               pending = null;
               RecipeManager manager = now.manager().get();
               if (manager != null) {
                  readRecipes(manager, now.registries());
               }
            }
         }
      }
   }

   private static void readRecipes(RecipeManager manager, Provider registries) {
      DynamicOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
      Map<Identifier, JsonObject> taken = new HashMap<>();
      Map<Identifier, RecipeHolder<?>> loaded = KitchenRecipes.byName(manager);
      loaded.forEach((id, holder) -> {
         if (isOfFarmersDelight(id)) {
            try {
               JsonElement json = (JsonElement)Recipe.CODEC.encodeStart(ops, holder.value()).getOrThrow(JsonParseException::new);
               if (json.isJsonObject()) {
                  plain(json.getAsJsonObject()).ifPresent(recipe -> taken.put(id, recipe));
               }
            } catch (RuntimeException broken) {
               CookingAnims.LOGGER.warn("Could not read the recipe {} for the cutting board", id, broken);
            }
         }
      });
      List<AssemblyRecipes.Assembly> read = new ArrayList<>();
      cutting = loaded.values()
         .stream()
         .<Recipe>map(RecipeHolder::value)
         .filter(CuttingBoardRecipe.class::isInstance)
         .map(CuttingBoardRecipe.class::cast)
         .toList();
      taken.forEach((id, json) -> {
         try {
            asLoaded(parse(id, json, null, registries), loaded.get(id), registries).ifPresent(read::add);
         } catch (RuntimeException broken) {
            CookingAnims.LOGGER.error("Could not read the recipe {} for the cutting board", id, broken);
         }
      });
      candidates = List.copyOf(read);
      collected = Set.copyOf(taken.keySet());
      server = new WeakReference<>(manager);
      serverRegistries = registries;
      ModestMeals.load(null, loaded);
      chosen = null;
      CookingAnims.LOGGER.info("{} crafting recipes of Farmer's Delight may be put together on the cutting board", read.size());
   }

   private static List<AssemblyRecipes.Assembly> tagged(Collection<RecipeHolder<?>> recipes) {
      List<AssemblyRecipes.Assembly> found = new ArrayList<>();
      Provider registries = serverRegistries;

      for (RecipeHolder<?> holder : recipes) {
         boolean plain = holder.value() instanceof ShapedRecipe || holder.value() instanceof ShapelessRecipe;
         if (plain && !collected.contains(holder.id().identifier()) && RecipeParts.result(holder.value()).is(ASSEMBLED)) {
            try {
               fromCraft(holder, registries)
                  .ifPresentOrElse(
                     found::add,
                     () -> CookingAnims.LOGGER
                        .warn(
                           "The recipe {} is tagged for the cutting board, but the board cannot lay it: it needs two to nine ingredients of more than one kind and a result without components of its own",
                           holder.id()
                        )
                  );
            } catch (RuntimeException broken) {
               CookingAnims.LOGGER.warn("Could not read the recipe {} for the cutting board", holder.id(), broken);
            }
         }
      }

      return found;
   }

   public static Optional<AssemblyRecipes.Assembly> fromCraft(RecipeHolder<?> holder, Provider registries) {
      if (!RecipeParts.result(holder.value()).getComponentsPatch().isEmpty()) {
         return Optional.empty();
      }

      JsonElement json = (JsonElement)Recipe.CODEC
         .encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), holder.value())
         .getOrThrow(JsonParseException::new);
      return json.isJsonObject()
         ? plain(json.getAsJsonObject())
            .flatMap(recipe -> parse(holder.id().identifier(), recipe, null, registries))
            .map(dish -> holder.value() instanceof CraftingRecipe crafting ? dish.madeBy(crafting) : dish)
         : Optional.empty();
   }

   private static Optional<AssemblyRecipes.Assembly> asLoaded(Optional<AssemblyRecipes.Assembly> read, RecipeHolder<?> live, Provider registries) {
      if (!read.isEmpty() && live != null && live.value() instanceof CraftingRecipe crafting) {
         AssemblyRecipes.Assembly dish = read.get();
         return dish.recipe() != crafting && !sameAsFarAsKnown(dish.recipe(), crafting, registries)
            ? readAnew(live, registries)
            : Optional.of(dish.madeBy(crafting));
      } else {
         return Optional.empty();
      }
   }

   private static Optional<AssemblyRecipes.Assembly> readAnew(RecipeHolder<?> recipe, Provider registries) {
      return !(recipe.value() instanceof ShapedRecipe) && !(recipe.value() instanceof ShapelessRecipe) ? Optional.empty() : fromCraft(recipe, registries);
   }

   private static boolean sameAsFarAsKnown(CraftingRecipe read, CraftingRecipe loaded, Provider registries) {
      try {
         return same(read, loaded, registries);
      } catch (RuntimeException unwritten) {
         return read.getClass() == loaded.getClass();
      }
   }

   private static boolean same(CraftingRecipe read, CraftingRecipe loaded, Provider registries) {
      ItemStack result = RecipeParts.result(read);
      ItemStack other = RecipeParts.result(loaded);
      DynamicOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
      return read.getClass() == loaded.getClass()
         && ItemStack.isSameItemSameComponents(result, other)
         && result.getCount() == other.getCount()
         && written(RecipeParts.ingredients(read), ops).equals(written(RecipeParts.ingredients(loaded), ops));
   }

   private static List<JsonElement> written(List<Ingredient> ingredients, DynamicOps<JsonElement> ops) {
      return ingredients.stream().map(ingredient -> (JsonElement)Ingredient.CODEC.encodeStart(ops, ingredient).getOrThrow(JsonParseException::new)).toList();
   }

   private static boolean isOfFarmersDelight(Identifier id) {
      return id.getNamespace().equals("lamplight") || Platform.INSTANCE.isFarmersDelightAddon(id.getNamespace());
   }

   private static Optional<JsonObject> plain(JsonObject json) {
      String type = string(json, "type");
      JsonObject recipe = json;
      if (DOUGH.equals(type)) {
         recipe = json.deepCopy();
         JsonArray ingredients = new JsonArray();
         ingredients.add(item("minecraft:wheat"));
         ingredients.add(item("minecraft:water_bucket"));
         recipe.add("ingredients", ingredients);
         JsonObject result = new JsonObject();
         result.addProperty("id", FarmersDelightContent.id("wheat_dough").toString());
         recipe.add("result", result);
      }

      List<JsonElement> named = named(recipe);
      if (named != null && named.size() >= 2 && named.size() <= 9 && !named.stream().allMatch(named.get(0)::equals)) {
         JsonElement result = recipe.get("result");
         String name = result == null
            ? null
            : (result.isJsonObject() ? resultName(result.getAsJsonObject()) : (result.isJsonPrimitive() ? result.getAsString() : null));
         Identifier item = name == null ? null : Identifier.tryParse(name);
         return item != null && BuiltInRegistries.ITEM.containsKey(item) ? Optional.of(recipe) : Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   private static String resultName(JsonObject result) {
      String id = string(result, "id");
      return id != null ? id : string(result, "item");
   }

   static Optional<AssemblyRecipes.Assembly> parse(Identifier id, JsonObject json, JsonArray any, Provider registries) {
      DynamicOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
      JsonObject full = any == null ? json : ModestMeals.expand(json, any).getAsJsonObject();
      Recipe<?> recipe = (Recipe<?>)Recipe.CODEC.parse(ops, full).getOrThrow(JsonParseException::new);
      List<JsonElement> named = named(full);
      List<JsonElement> written = named(json);
      if (recipe instanceof CraftingRecipe crafting && named != null && written != null && !named.isEmpty() && laysLikeACraftingTable(full, crafting)) {
         List<Ingredient> ingredients = new ArrayList<>();
         List<Integer> slots = new ArrayList<>();
         if (crafting instanceof ShapedRecipe shaped) {
            List<Optional<Ingredient>> all = shaped.getIngredients();

            for (int i = 0; i < all.size(); i++) {
               if (all.get(i).isPresent()) {
                  ingredients.add(all.get(i).get());
                  slots.add(i / shaped.getWidth() * 3 + i % shaped.getWidth());
               }
            }
         } else if (!RecipeParts.ingredients(crafting).isEmpty()) {
            ingredients.addAll(RecipeParts.ingredients(crafting));
         } else {
            named.forEach(ingredient -> ingredients.add((Ingredient)Ingredient.CODEC.parse(ops, ingredient).getOrThrow(JsonParseException::new)));
         }

         while (slots.size() < ingredients.size()) {
            slots.add(slots.size());
         }

         if (ingredients.size() == named.size() && ingredients.size() <= 9) {
            ItemStack result = RecipeParts.result(crafting);
            if (result.isEmpty() && json.has("result") && json.get("result").isJsonObject()) {
               result = ItemStack.CODEC.parse(ops, json.get("result")).result().orElse(ItemStack.EMPTY);
            }

            if (result.isEmpty()) {
               return Optional.empty();
            }

            int base = 0;
            AssemblyRecipes.Base kind = AssemblyRecipes.Base.FIRST;

            for (AssemblyRecipes.Base candidate : AssemblyRecipes.Base.values()) {
               for (String word : candidate.words) {
                  for (int i = 0; i < written.size(); i++) {
                     if (names(written.get(i), word)) {
                        base = i;
                        kind = candidate;
                        return Optional.of(
                           new AssemblyRecipes.Assembly(
                              id, crafting, List.copyOf(ingredients), slots.stream().mapToInt(Integer::intValue).toArray(), base, kind, result.copy(), json
                           )
                        );
                     }
                  }
               }
            }

            return Optional.of(
               new AssemblyRecipes.Assembly(
                  id, crafting, List.copyOf(ingredients), slots.stream().mapToInt(Integer::intValue).toArray(), base, kind, result.copy(), json
               )
            );
         } else {
            return Optional.empty();
         }
      } else {
         return Optional.empty();
      }
   }

   private static boolean laysLikeACraftingTable(JsonObject json, CraftingRecipe crafting) {
      String type = string(json, "type");
      return "minecraft:crafting_shapeless".equals(type)
         || "minecraft:crafting_shaped".equals(type)
         || DOUGH.equals(type)
         || crafting instanceof ShapedRecipe
         || crafting instanceof ShapelessRecipe;
   }

   private static List<JsonElement> named(JsonObject json) {
      List<JsonElement> named = new ArrayList<>();
      if (json.has("ingredients") && json.get("ingredients").isJsonArray()) {
         json.getAsJsonArray("ingredients").forEach(named::add);
         return named;
      }

      if (json.has("pattern") && json.get("pattern").isJsonArray() && json.has("key") && json.get("key").isJsonObject()) {
         JsonObject key = json.getAsJsonObject("key");

         for (JsonElement row : json.getAsJsonArray("pattern")) {
            for (char symbol : row.getAsString().toCharArray()) {
               if (symbol != ' ') {
                  JsonElement ingredient = key.get(String.valueOf(symbol));
                  if (ingredient == null) {
                     return null;
                  }

                  named.add(ingredient);
               }
            }
         }

         return named;
      } else {
         return null;
      }
   }

   private static JsonElement item(String id) {
      return new JsonPrimitive(id);
   }

   private static boolean names(JsonElement ingredient, String word) {
      if (ingredient.isJsonArray()) {
         for (JsonElement choice : ingredient.getAsJsonArray()) {
            if (names(choice, word)) {
               return true;
            }
         }

         return false;
      } else {
         String name;
         if (ingredient.isJsonPrimitive()) {
            name = ingredient.getAsString();
            name = name.startsWith("#") ? name.substring(1) : name;
         } else {
            if (!ingredient.isJsonObject()) {
               return false;
            }

            JsonObject object = ingredient.getAsJsonObject();
            name = object.has("item") ? string(object, "item") : string(object, "tag");
         }

         Identifier id = name == null ? null : Identifier.tryParse(name);
         return id != null && id.getPath().contains(word);
      }
   }

   private static String string(JsonObject json, String key) {
      JsonElement value = json.get(key);
      return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
   }

   public static boolean isDish(Item item) {
      return all().stream().anyMatch(dish -> dish.result().is(item));
   }

   public static boolean isIngredient(ItemStack item) {
      for (AssemblyRecipes.Assembly assembly : all()) {
         for (Ingredient ingredient : assembly.ingredients()) {
            if (ingredient.test(item)) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean goesUnder(List<ItemStack> layers, ItemStack item) {
      if (layers.isEmpty()) {
         return false;
      }

      List<ItemStack> under = new ArrayList<>(layers.size() + 1);
      under.add(item);
      under.addAll(layers);

      for (AssemblyRecipes.Assembly assembly : all()) {
         if (assembly.kind() != AssemblyRecipes.Base.FIRST
            && assembly.ingredients().get(assembly.base()).test(item)
            && assign(assembly, layers, false) != null
            && assign(assembly, under, false) != null) {
            return true;
         }
      }

      return false;
   }

   public static boolean fits(List<ItemStack> layers) {
      for (AssemblyRecipes.Assembly assembly : all()) {
         if (assign(assembly, layers, false) != null) {
            return true;
         }
      }

      return false;
   }

   public static boolean canGrow(List<ItemStack> layers) {
      for (AssemblyRecipes.Assembly assembly : all()) {
         if (assembly.ingredients().size() > layers.size() && assign(assembly, layers, false) != null) {
            return true;
         }
      }

      return false;
   }

   public static Optional<AssemblyRecipes.Assembly> complete(List<ItemStack> layers) {
      for (AssemblyRecipes.Assembly assembly : all()) {
         if (assign(assembly, layers, true) != null) {
            return Optional.of(assembly);
         }
      }

      return Optional.empty();
   }

   public static int[] assign(AssemblyRecipes.Assembly assembly, List<ItemStack> layers, boolean all) {
      List<Ingredient> ingredients = assembly.ingredients();
      if (!layers.isEmpty() && layers.size() <= ingredients.size() && (!all || layers.size() == ingredients.size())) {
         int[] taken = new int[layers.size()];
         boolean[] used = new boolean[ingredients.size()];
         int bottomOnly = assembly.kind() == AssemblyRecipes.Base.FIRST ? -1 : assembly.base();
         return assign(ingredients, layers, 0, used, taken, bottomOnly) ? taken : null;
      } else {
         return null;
      }
   }

   private static boolean assign(List<Ingredient> ingredients, List<ItemStack> layers, int next, boolean[] used, int[] taken, int bottomOnly) {
      if (next == layers.size()) {
         return true;
      }

      for (int i = 0; i < ingredients.size(); i++) {
         if (!used[i] && (i != bottomOnly || next == 0) && ingredients.get(i).test(layers.get(next))) {
            used[i] = true;
            taken[next] = i;
            if (assign(ingredients, layers, next + 1, used, taken, bottomOnly)) {
               return true;
            }

            used[i] = false;
         }
      }

      return false;
   }

   public record Assembly(
      Identifier id, CraftingRecipe recipe, List<Ingredient> ingredients, int[] slots, int base, AssemblyRecipes.Base kind, ItemStack result, JsonObject json
   ) {
      public AssemblyRecipes.Finish finish() {
         if (this.kind == AssemblyRecipes.Base.BOWL) {
            return this.isTossed() ? AssemblyRecipes.Finish.TOSS : AssemblyRecipes.Finish.ARRANGE;
         }

         if (this.isBlock()) {
            return AssemblyRecipes.Finish.PRESS;
         }

         if (BuiltInRegistries.ITEM.getKey(this.result.getItem()).getPath().endsWith("dough")) {
            return AssemblyRecipes.Finish.KNEAD;
         }

         return switch (this.kind) {
            case BREAD -> this.isWrap() ? AssemblyRecipes.Finish.ROLL : (this.isClosed() ? AssemblyRecipes.Finish.PRESS : AssemblyRecipes.Finish.SANDWICH);
            case STICK -> !this.result.is(KitchenTags.FROZEN) && !this.ingredients.stream().anyMatch(in -> in.test(new ItemStack(Items.ICE)))
               ? AssemblyRecipes.Finish.SKEWER
               : AssemblyRecipes.Finish.FREEZE;
            case RICE -> this.result.is(KitchenTags.ARRANGED) ? AssemblyRecipes.Finish.ARRANGE : AssemblyRecipes.Finish.SHAPE;
            default -> this.kind.finish();
         };
      }

      private boolean isClosed() {
         for (int i = 0; i < this.ingredients.size(); i++) {
            if (i != this.base && this.ingredients.get(i).equals(this.ingredients.get(this.base))) {
               return true;
            }
         }

         return false;
      }

      public boolean inBook() {
         return !this.json.has("lamplight:hidden");
      }

      private boolean isWrap() {
         String name = BuiltInRegistries.ITEM.getKey(this.result.getItem()).getPath();
         return this.result.is(KitchenTags.WRAPPED) || name.contains("wrap") || name.contains("burrito");
      }

      private boolean isTossed() {
         if (this.result.is(KitchenTags.TOSSED)) {
            return true;
         }

         if (!this.result.is(KitchenTags.ARRANGED) && !this.isBlock()) {
            for (int i = 0; i < this.ingredients.size(); i++) {
               ItemStack[] choices = RecipeParts.items(this.ingredients.get(i));
               if (i != this.base && choices.length != 0) {
                  ItemStack food = choices[0];
                  boolean meat = food.is(ItemTags.MEAT);
                  String name = BuiltInRegistries.ITEM.getKey(food.getItem()).getPath();
                  if (meat || food.is(ItemTags.FISHES) || food.is(KitchenTags.CRACKED) || name.contains("egg") || name.contains("bacon")) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      }

      public boolean isBlock() {
         return this.result.getItem() instanceof BlockItem;
      }

      private AssemblyRecipes.Assembly madeBy(CraftingRecipe made) {
         return made == this.recipe
            ? this
            : new AssemblyRecipes.Assembly(this.id, made, this.ingredients, this.slots, this.base, this.kind, this.result, this.json);
      }
   }

   public enum Base {
      BOWL("bowl", AssemblyRecipes.Finish.TOSS),
      BOTTLE("glass_bottle", AssemblyRecipes.Finish.PRESS),
      BREAD(AssemblyRecipes.Finish.PRESS, "bread", "burger"),
      TORTILLA(AssemblyRecipes.Finish.ROLL, "tortilla", "flatbread"),
      TOAST("toast", AssemblyRecipes.Finish.PRESS),
      CRUST("pie_crust", AssemblyRecipes.Finish.PRESS),
      STICK(AssemblyRecipes.Finish.SKEWER, "stick", "rods/wooden", "blaze_rod"),
      KELP("kelp", AssemblyRecipes.Finish.ROLL),
      RICE("rice", AssemblyRecipes.Finish.ROLL),
      WHEAT(AssemblyRecipes.Finish.KNEAD, "wheat", "dough", "flour"),
      FIRST(null, AssemblyRecipes.Finish.PRESS);

      private final String[] words;
      private final AssemblyRecipes.Finish finish;

      Base(String word, AssemblyRecipes.Finish finish) {
         this(finish, word == null ? new String[0] : new String[]{word});
      }

      Base(AssemblyRecipes.Finish finish, String... words) {
         this.words = words;
         this.finish = finish;
      }

      public AssemblyRecipes.Finish finish() {
         return this.finish;
      }
   }

   private record Chosen(List<AssemblyRecipes.Assembly> all, Set<Identifier> ids, ListTag book) {
   }

   public enum Finish {
      PRESS,
      TOSS,
      ROLL,
      SKEWER,
      KNEAD,
      ARRANGE,
      SANDWICH,
      SHAPE,
      FREEZE;
   }

   private record Pending(WeakReference<RecipeManager> manager, Provider registries) {
   }
}
