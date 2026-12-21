package com.aura.lamplight.ambrosia.cookinganims;

import com.mojang.datafixers.util.Either;
import com.aura.lamplight.mixin.ambrosia.cookinganims.ShapedRecipeAccessor;
import com.aura.lamplight.mixin.ambrosia.cookinganims.ShapelessRecipeAccessor;
import com.aura.lamplight.mixin.ambrosia.cookinganims.SingleItemRecipeAccessor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet.ListBacked;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import org.jspecify.annotations.Nullable;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;
import com.aura.lamplight.ambrosia.cookinganims.delight.CuttingBoardRecipe;

public final class RecipeParts {
   public static final Ingredient NOTHING = emptyTag(TagKey.create(Registries.ITEM, CookingAnims.id("nothing")));
   private static final List<String> RESULT_NAMES = List.of("getResultItem", "getOutput");
   private static final ClassValue<Method> RESULT_METHODS = new ClassValue<Method>() {
      protected Method computeValue(Class<?> type) {
         for (String name : RecipeParts.RESULT_NAMES) {
            try {
               Method method = type.getMethod(name);
               Class<?> returns = method.getReturnType();
               if (returns == ItemStack.class || returns == ItemStackTemplate.class) {
                  return method;
               }
            } catch (NoSuchMethodException | RuntimeException var6) {
            }
         }

         return null;
      }
   };

   private RecipeParts() {
   }

   public static boolean isGap(Ingredient ingredient) {
      return ingredient == NOTHING;
   }

   public static Ingredient emptyTag(final TagKey<Item> tag) {
      return Ingredient.of(new ListBacked<Item>() {
         protected List<Holder<Item>> contents() {
            return List.of();
         }

         public boolean isBound() {
            return true;
         }

         public Either<TagKey<Item>, List<Holder<Item>>> unwrap() {
            return Either.left(tag);
         }

         public Optional<TagKey<Item>> unwrapKey() {
            return Optional.of(tag);
         }

         public boolean contains(Holder<Item> value) {
            return false;
         }
      });
   }

   public static ItemStack[] items(Ingredient ingredient) {
      return ingredient.items().map(ItemStack::new).toArray(ItemStack[]::new);
   }

   public static List<Ingredient> ingredients(Recipe<?> recipe) {
      return switch (recipe) {
         case CookingPotRecipe cooking -> cooking.input();
         case CuttingBoardRecipe cutting -> List.of(cutting.getInput());
         case SingleItemRecipe single -> List.of(single.input());
         case ShapedRecipe shaped -> shaped.getIngredients().stream().flatMap(Optional::stream).toList();
         case ShapelessRecipe shapeless -> ((ShapelessRecipeAccessor)shapeless).cookinganims$ingredients();
         default -> recipe.placementInfo().ingredients();
      };
   }

   public static ItemStack result(Recipe<?> recipe) {
      ItemStackTemplate result = switch (recipe) {
         case CookingPotRecipe cooking -> cooking.result();
         case CuttingBoardRecipe cutting -> cutting.getResults().isEmpty() ? null : (ItemStackTemplate)cutting.getResults().getFirst();
         case SingleItemRecipe single -> ((SingleItemRecipeAccessor)single).cookinganims$result();
         case ShapedRecipe shaped -> ((ShapedRecipeAccessor)shaped).cookinganims$result();
         case ShapelessRecipe shapeless -> ((ShapelessRecipeAccessor)shapeless).cookinganims$result();
         default -> null;
      };
      return result != null ? result.create() : ownResult(recipe);
   }

   private static ItemStack ownResult(Recipe<?> recipe) {
      Method method = RESULT_METHODS.get(recipe.getClass());
      if (method == null) {
         return ItemStack.EMPTY;
      }

      try {
         return switch (method.invoke(recipe)) {
            case ItemStack stack -> stack;
            case ItemStackTemplate template -> template.create();
            case null, default -> ItemStack.EMPTY;
         };
      } catch (ReflectiveOperationException | RuntimeException e) {
         return ItemStack.EMPTY;
      }
   }

   public static List<ItemStack> results(CuttingBoardRecipe recipe) {
      return recipe.getResults().stream().<ItemStack>map(ItemStackTemplate::create).toList();
   }

   public static ItemStack container(CookingPotRecipe recipe) {
      ItemStackTemplate container = recipe.container();
      return container == null ? ItemStack.EMPTY : container.create();
   }

   public static @Nullable Item remainder(Item item) {
      ItemStackTemplate remainder = item.getCraftingRemainder();
      return remainder == null ? null : (Item)remainder.item().value();
   }

   public static boolean hasRemainder(Item item) {
      return item.getCraftingRemainder() != null;
   }
}
