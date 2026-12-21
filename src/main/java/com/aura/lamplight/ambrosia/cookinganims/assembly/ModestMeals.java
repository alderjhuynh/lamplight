package com.aura.lamplight.ambrosia.cookinganims.assembly;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import java.io.Reader;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class ModestMeals {
   static final String ANY = "lamplight:meal_ingredient";
   static final String HIDDEN = "lamplight:hidden";
   static final String ITEMS = "meal_ingredients";
   private static final Identifier SERIALIZER = Identifier.fromNamespaceAndPath("modest_meals", "meal_crafting");
   private static final String ANY_INGREDIENT = "modest_meals:any_ingredient";
   private static final String TYPES = "modest_meals/meal_types";
   private static final String CRAFTING_TABLE = "crafting_table";
   private static final String PROFILES = "com.evandev.modest_meals.food.ingredient.IngredientProfileManager";
   private static final String FILLINGS = "abcdefghi";
   private static final int GRID = 9;
   private static volatile RecipeHolder<?> recipe;
   private static volatile List<JsonObject> types = List.of();

   private ModestMeals() {
   }

   static void load(ResourceManager resources, Map<Identifier, RecipeHolder<?>> loaded) {
      RecipeHolder<?> found = null;

      for (RecipeHolder<?> holder : loaded.values()) {
         if (holder.value() instanceof CraftingRecipe && SERIALIZER.equals(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()))) {
            found = holder;
            break;
         }
      }

      List<JsonObject> read = new ArrayList<>();
      if (found != null && resources != null) {
         for (Entry<Identifier, Resource> file : resources.listResources("modest_meals/meal_types", path -> path.getPath().endsWith(".json")).entrySet()) {
            try (Reader reader = file.getValue().openAsReader()) {
               JsonObject type = JsonParser.parseReader(reader).getAsJsonObject();
               if ("crafting_table".equals(string(type, "station", "crafting_table"))) {
                  read.add(type);
               }
            } catch (Exception broken) {
               CookingAnims.LOGGER.warn("Could not read Modest Meals' meal type {} for the cutting board", file.getKey(), broken);
            }
         }
      }

      recipe = found;
      types = List.copyOf(read);
   }

   static Optional<Identifier> recipeId() {
      RecipeHolder<?> holder = recipe;
      return holder != null && !types.isEmpty() ? Optional.of(holder.id().identifier()) : Optional.empty();
   }

   static List<AssemblyRecipes.Assembly> dishes(List<Identifier> ingredients) {
      RecipeHolder<?> holder = recipe;
      if (holder != null && holder.value() instanceof CraftingRecipe crafting && !types.isEmpty() && !ingredients.isEmpty()) {
         Provider registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
         JsonArray any = choices(ingredients);
         List<AssemblyRecipes.Assembly> named = new ArrayList<>();
         List<AssemblyRecipes.Assembly> free = new ArrayList<>();
         Set<Identifier> ids = new HashSet<>();

         for (JsonObject type : types) {
            try {
               ModestMeals.Meal meal = ModestMeals.Meal.of(type);
               if (meal != null) {
                  for (JsonElement element : array(type, "item_overrides")) {
                     JsonObject dish = meal.named(element.getAsJsonObject());
                     if (dish != null) {
                        Identifier result = Identifier.parse(string(element.getAsJsonObject(), "result", ""));
                        add(
                           named,
                           unique(ids, CookingAnims.id("modest_meals/" + result.getNamespace() + "/" + result.getPath())),
                           dish,
                           any,
                           crafting,
                           registries
                        );
                     }
                  }

                  for (int count = meal.least; count <= meal.most; count++) {
                     add(free, unique(ids, CookingAnims.id("modest_meals/" + meal.path + "/" + count)), meal.free(count), any, crafting, registries);
                  }
               }
            } catch (RuntimeException broken) {
               CookingAnims.LOGGER.warn("Could not put Modest Meals' meal type {} on the cutting board", string(type, "id", "?"), broken);
            }
         }

         List<AssemblyRecipes.Assembly> all = new ArrayList<>(named);
         all.addAll(free);
         return all;
      } else {
         return List.of();
      }
   }

   static List<Identifier> ingredients() {
      RecipeHolder<?> holder = recipe;
      if (holder != null && !types.isEmpty()) {
         List<Identifier> found = new ArrayList<>();

         try {
            Class<?> profiles = Class.forName(
               "com.evandev.modest_meals.food.ingredient.IngredientProfileManager", true, holder.value().getClass().getClassLoader()
            );
            Method isIngredient = profiles.getMethod("isIngredient", ItemStack.class);

            for (Item item : BuiltInRegistries.ITEM) {
               if (item != Items.AIR && (Boolean)isIngredient.invoke(null, new ItemStack(item))) {
                  found.add(BuiltInRegistries.ITEM.getKey(item));
               }
            }

            return found;
         } catch (ReflectiveOperationException | LinkageError | ClassCastException missing) {
            CookingAnims.LOGGER.warn("Could not ask Modest Meals for its ingredients; any food goes into its meals on the board", missing);
            found.clear();

            for (Item item : BuiltInRegistries.ITEM) {
               if (new ItemStack(item).has(DataComponents.FOOD)) {
                  found.add(BuiltInRegistries.ITEM.getKey(item));
               }
            }

            return found;
         }
      } else {
         return List.of();
      }
   }

   static CompoundTag entry(List<Identifier> ingredients) {
      ListTag items = new ListTag();
      ingredients.forEach(item -> items.add(StringTag.valueOf(item.toString())));
      CompoundTag entry = new CompoundTag();
      entry.put("meal_ingredients", items);
      return entry;
   }

   static List<Identifier> read(CompoundTag entry) {
      if (!(entry.get("meal_ingredients") instanceof ListTag)) {
         return null;
      }

      ListTag items = entry.getListOrEmpty("meal_ingredients");
      List<Identifier> read = new ArrayList<>();

      for (int i = 0; i < items.size(); i++) {
         Identifier id = Identifier.tryParse(items.getStringOr(i, ""));
         if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            read.add(id);
         }
      }

      return read;
   }

   static JsonArray choices(List<Identifier> items) {
      JsonArray choices = new JsonArray();

      for (Identifier item : items) {
         JsonObject choice = new JsonObject();
         choice.addProperty("item", item.toString());
         choices.add(choice);
      }

      return choices;
   }

   static JsonElement expand(JsonElement json, JsonArray any) {
      if (json.isJsonObject()) {
         JsonObject object = json.getAsJsonObject();
         if (object.has("lamplight:meal_ingredient")) {
            return any;
         }

         JsonObject copy = new JsonObject();
         object.entrySet().forEach(entry -> copy.add((String)entry.getKey(), expand((JsonElement)entry.getValue(), any)));
         return copy;
      } else if (json.isJsonArray()) {
         JsonArray copy = new JsonArray();
         json.getAsJsonArray().forEach(element -> copy.add(expand(element, any)));
         return copy;
      } else {
         return json;
      }
   }

   private static void add(List<AssemblyRecipes.Assembly> to, Identifier id, JsonObject json, JsonArray any, CraftingRecipe crafting, Provider registries) {
      if (json != null) {
         AssemblyRecipes.parse(id, json, any, registries)
            .ifPresent(
               dish -> to.add(
                  new AssemblyRecipes.Assembly(dish.id(), crafting, dish.ingredients(), dish.slots(), dish.base(), dish.kind(), dish.result(), dish.json())
               )
            );
      }
   }

   private static Identifier unique(Set<Identifier> taken, Identifier id) {
      Identifier free = id;

      for (int i = 2; !taken.add(free); i++) {
         free = id.withSuffix("_" + i);
      }

      return free;
   }

   private static JsonElement ingredient(String written) {
      JsonArray choices = new JsonArray();

      for (String choice : written.split("\\|")) {
         String name = choice.trim();
         JsonObject json = new JsonObject();
         if (name.startsWith("#")) {
            Identifier tag = Identifier.tryParse(name.substring(1));
            if (tag == null || BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, tag)).map(set -> set.size() == 0).orElse(true)) {
               continue;
            }

            json.addProperty("tag", tag.toString());
         } else {
            Identifier item = Identifier.tryParse(name);
            if (item == null || !BuiltInRegistries.ITEM.containsKey(item)) {
               continue;
            }

            json.addProperty("item", item.toString());
         }

         choices.add(json);
      }

      return (JsonElement)(choices.isEmpty() ? null : (choices.size() == 1 ? choices.get(0) : choices));
   }

   private static JsonObject marker() {
      JsonObject any = new JsonObject();
      any.addProperty("lamplight:meal_ingredient", true);
      return any;
   }

   private static JsonObject result(String item, int count) {
      JsonObject result = new JsonObject();
      result.addProperty("id", item);
      result.addProperty("count", count);
      return result;
   }

   private static List<JsonElement> array(JsonObject json, String key) {
      List<JsonElement> list = new ArrayList<>();
      if (json.has(key) && json.get(key).isJsonArray()) {
         json.getAsJsonArray(key).forEach(list::add);
      }

      return list;
   }

   private static String string(JsonObject json, String key, String otherwise) {
      JsonElement value = json.get(key);
      return value != null && value.isJsonPrimitive() ? value.getAsString() : otherwise;
   }

   private static int number(JsonObject json, String key, int otherwise) {
      JsonElement value = json.get(key);
      return value != null && value.isJsonPrimitive() ? value.getAsInt() : otherwise;
   }

   private record Meal(String path, String item, List<String> pattern, JsonObject key, List<JsonElement> base, int least, int most) {
      static ModestMeals.Meal of(JsonObject type) {
         String item = ModestMeals.string(type, "item", null);
         Identifier id = Identifier.tryParse(ModestMeals.string(type, "id", ""));
         if (item != null && id != null && BuiltInRegistries.ITEM.containsKey(Identifier.parse(item))) {
            List<String> pattern = new ArrayList<>();
            JsonObject key = new JsonObject();
            List<JsonElement> base = new ArrayList<>();
            int cells;
            if (type.has("shape")) {
               JsonObject shape = type.getAsJsonObject("shape");
               JsonObject written = shape.getAsJsonObject("key");
               cells = 0;

               for (JsonElement row : shape.getAsJsonArray("pattern")) {
                  StringBuilder line = new StringBuilder();

                  for (char symbol : row.getAsString().toCharArray()) {
                     String value = symbol == ' ' ? null : ModestMeals.string(written, String.valueOf(symbol), null);
                     if (value == null) {
                        line.append(' ');
                     } else if ("modest_meals:any_ingredient".equals(value)) {
                        line.append('#');
                        cells++;
                     } else {
                        JsonElement pinned = ModestMeals.ingredient(value);
                        if (pinned == null) {
                           return null;
                        }

                        char own = Character.toUpperCase(symbol);
                        key.add(String.valueOf(own), pinned);
                        line.append(own);
                     }
                  }

                  pattern.add(line.toString());
               }
            } else {
               for (JsonElement element : ModestMeals.array(type, "base")) {
                  JsonElement ingredient = element.getAsJsonObject().get("ingredient");
                  if (ingredient == null) {
                     return null;
                  }

                  base.add(ingredient);
               }

               cells = 9 - base.size();
            }

            int most = Math.min(cells, ModestMeals.number(type, "max_ingredients", cells));
            int least = Math.max(1, ModestMeals.number(type, "min_ingredients", 1));
            return least > most ? null : new ModestMeals.Meal(id.getPath(), item, pattern, key, base, least, most);
         } else {
            return null;
         }
      }

      JsonObject free(int count) {
         List<JsonElement> fillings = new ArrayList<>();

         for (int i = 0; i < count; i++) {
            fillings.add(ModestMeals.marker());
         }

         JsonObject json = this.dish(fillings, ModestMeals.result(this.item, 1));
         json.addProperty("lamplight:hidden", true);
         return json;
      }

      JsonObject named(JsonObject override) {
         String result = ModestMeals.string(override, "result", null);
         if (result != null && !override.has("base") && BuiltInRegistries.ITEM.containsKey(Identifier.parse(result))) {
            List<JsonElement> fillings = new ArrayList<>();

            for (JsonElement written : ModestMeals.array(override, "ingredients")) {
               JsonElement filling = ModestMeals.ingredient(written.getAsString());
               if (filling == null) {
                  return null;
               }

               fillings.add(filling);
            }

            return !fillings.isEmpty() && fillings.size() <= this.most
               ? this.dish(fillings, ModestMeals.result(result, ModestMeals.number(override, "count", 1)))
               : null;
         } else {
            return null;
         }
      }

      private JsonObject dish(List<JsonElement> fillings, JsonObject result) {
         JsonObject json = new JsonObject();
         json.add("result", result);
         if (this.pattern.isEmpty()) {
            json.addProperty("type", "minecraft:crafting_shapeless");
            JsonArray ingredients = new JsonArray();
            this.base.forEach(ingredients::add);
            fillings.forEach(ingredients::add);
            json.add("ingredients", ingredients);
            return json;
         }

         json.addProperty("type", "minecraft:crafting_shaped");
         JsonObject keys = this.key.deepCopy();
         JsonArray rows = new JsonArray();
         int next = 0;

         for (String row : this.pattern) {
            StringBuilder line = new StringBuilder();

            for (char symbol : row.toCharArray()) {
               if (symbol != '#') {
                  line.append(symbol);
               } else if (next < fillings.size()) {
                  char filling = "abcdefghi".charAt(next);
                  keys.add(String.valueOf(filling), fillings.get(next));
                  line.append(filling);
                  next++;
               } else {
                  line.append(' ');
               }
            }

            rows.add(line.toString());
         }

         json.add("pattern", rows);
         json.add("key", keys);
         return json;
      }
   }
}
