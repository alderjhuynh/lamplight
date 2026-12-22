package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema.SlotGroup;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.cookinganims.Cookable;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class StationRecipes {
   public static final String ACTION_OFFER = "offer";
   public static final String ONE = "one";

   private StationRecipes() {
   }

   public static <T> List<StationRecipes.Candidate<T>> candidates(List<T> recipes, Function<T, Identifier> id, Function<T, List<Ingredient>> ingredients) {
      List<StationRecipes.Candidate<T>> out = new ArrayList<>(recipes.size());

      for (T recipe : recipes) {
         out.add(StationRecipes.Candidate.of(recipe, id.apply(recipe), ingredients.apply(recipe)));
      }

      return out;
   }

   public static List<ItemStack> kinds(SlotStorage slots) {
      List<ItemStack> kinds = new ArrayList<>();

      for (int i = 0; i < slots.size(); i++) {
         add(kinds, slots.get(i));
      }

      return kinds;
   }

   public static int offer(SlotStorage slots, ItemStack offered, Function<List<ItemStack>, int[]> choose, int perSlot) {
      if (offered.isEmpty()) {
         return 0;
      }

      List<ItemStack> kinds = kinds(slots);
      List<ItemStack> with = new ArrayList<>();

      for (ItemStack kind : kinds) {
         with.add(kind.copy());
      }

      add(with, offered);
      int[] parts = choose.apply(with);
      if (parts != null && parts.length == with.size()) {
         int at = -1;

         for (int kind = 0; kind < with.size(); kind++) {
            int held = Math.min(with.get(kind).getCount(), parts[kind] * hold(with.get(kind), perSlot));
            int had = kind < kinds.size() ? kinds.get(kind).getCount() : 0;
            if (held < had) {
               return 0;
            }

            if (ItemStack.isSameItemSameComponents(with.get(kind), offered)) {
               at = kind;
            }
         }

         int had = at < kinds.size() ? kinds.get(at).getCount() : 0;
         int taken = Math.min(with.get(at).getCount(), parts[at] * hold(with.get(at), perSlot)) - had;
         if (taken <= 0) {
            return 0;
         }

         with.set(at, with.get(at).copyWithCount(had + taken));
         lay(slots, with, parts, perSlot);
         return taken;
      } else {
         return 0;
      }
   }

   public static boolean offerCarried(
      StationContext station, StationLogic logic, Player player, String group, SlotStorage slots, boolean one, Function<List<ItemStack>, int[]> choose
   ) {
      ItemStack carried = player.inventoryMenu.getCarried();
      SlotGroup slotGroup = (SlotGroup)station.type().schema().slotGroups().get(group);
      if (!carried.isEmpty()
         && slotGroup != null
         && slotGroup.rules().accepts().test(carried)
         && logic.mayPlace(station, player, new SlotRef(group, 0), carried)) {
         int taken = offer(slots, carried.copyWithCount(one ? 1 : carried.getCount()), choose, slotGroup.rules().limitFor(carried));
         if (taken <= 0) {
            return false;
         }

         carried.shrink(taken);
         player.inventoryMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
         return true;
      } else {
         return false;
      }
   }

   public static void add(List<ItemStack> kinds, ItemStack stack) {
      if (!stack.isEmpty()) {
         for (ItemStack kind : kinds) {
            if (ItemStack.isSameItemSameComponents(kind, stack)) {
               kind.grow(stack.getCount());
               return;
            }
         }

         kinds.add(stack.copy());
      }
   }

   public static boolean matches(List<Ingredient> ingredients, List<ItemStack> stacks) {
      List<Ingredient> wanted = ingredients.stream().filter(ingredientx -> !RecipeParts.isGap(ingredientx)).toList();
      List<ItemStack> items = stacks.stream().filter(stack -> !stack.isEmpty()).toList();
      if (wanted.size() != items.size()) {
         return false;
      }

      int[] holder = new int[items.size()];
      Arrays.fill(holder, -1);

      for (int ingredient = 0; ingredient < wanted.size(); ingredient++) {
         if (!give(ingredient, wanted, items, holder, new boolean[items.size()])) {
            return false;
         }
      }

      return true;
   }

   private static boolean give(int ingredient, List<Ingredient> wanted, List<ItemStack> items, int[] holder, boolean[] seen) {
      for (int item = 0; item < items.size(); item++) {
         if (!seen[item] && wanted.get(ingredient).test(items.get(item))) {
            seen[item] = true;
            if (holder[item] < 0 || give(holder[item], wanted, items, holder, seen)) {
               holder[item] = ingredient;
               return true;
            }
         }
      }

      return false;
   }

   public static <T> StationRecipes.Candidate<T> reads(List<StationRecipes.Candidate<T>> candidates, List<ItemStack> slots) {
      for (StationRecipes.Candidate<T> candidate : candidates) {
         if (!candidate.ingredients().isEmpty() && matches(candidate.ingredients(), slots)) {
            return candidate;
         }
      }

      return null;
   }

   public static int[] parts(List<Ingredient> ingredients, List<ItemStack> kinds) {
      if (!kinds.isEmpty() && kinds.size() <= ingredients.size()) {
         boolean[][] takes = new boolean[ingredients.size()][kinds.size()];
         boolean[] used = new boolean[kinds.size()];

         for (int i = 0; i < ingredients.size(); i++) {
            boolean any = false;

            for (int kind = 0; kind < kinds.size(); kind++) {
               takes[i][kind] = ingredients.get(i).test(kinds.get(kind));
               any |= takes[i][kind];
               used[kind] |= takes[i][kind];
            }

            if (!any) {
               return null;
            }
         }

         for (boolean kind : used) {
            if (!kind) {
               return null;
            }
         }

         int[][] best = new int[1][];
         assign(0, takes, kinds, new int[kinds.size()], best);
         return best[0];
      } else {
         return null;
      }
   }

   private static void assign(int ingredient, boolean[][] takes, List<ItemStack> kinds, int[] parts, int[][] best) {
      int unused = 0;

      for (int part : parts) {
         unused += part == 0 ? 1 : 0;
      }

      if (unused <= takes.length - ingredient) {
         if (ingredient != takes.length) {
            for (int kind = 0; kind < kinds.size(); kind++) {
               if (takes[ingredient][kind] && parts[kind] < kinds.get(kind).getCount()) {
                  parts[kind]++;
                  assign(ingredient + 1, takes, kinds, parts, best);
                  parts[kind]--;
               }
            }
         } else {
            if (best[0] == null || servings(kinds, parts) > servings(kinds, best[0])) {
               best[0] = (int[])parts.clone();
            }
         }
      }
   }

   private static int hold(ItemStack kind, int perSlot) {
      return Math.min(kind.getMaxStackSize(), perSlot);
   }

   public static int servings(List<ItemStack> kinds, int[] parts) {
      return servings(kinds, parts, Integer.MAX_VALUE);
   }

   private static int servings(List<ItemStack> kinds, int[] parts, int perSlot) {
      int servings = Integer.MAX_VALUE;

      for (int kind = 0; kind < parts.length; kind++) {
         servings = Math.min(servings, Math.min(kinds.get(kind).getCount(), parts[kind] * hold(kinds.get(kind), perSlot)) / parts[kind]);
      }

      return servings;
   }

   public static boolean fits(List<ItemStack> kinds, int[] parts) {
      return fits(kinds, parts, Integer.MAX_VALUE);
   }

   private static boolean fits(List<ItemStack> kinds, int[] parts, int perSlot) {
      for (int kind = 0; kind < parts.length; kind++) {
         if (kinds.get(kind).getCount() > parts[kind] * hold(kinds.get(kind), perSlot)) {
            return false;
         }
      }

      return true;
   }

   public static int kept(List<ItemStack> kinds, int[] parts) {
      return kept(kinds, parts, Integer.MAX_VALUE);
   }

   private static int kept(List<ItemStack> kinds, int[] parts, int perSlot) {
      int kept = 0;

      for (int kind = 0; kind < parts.length; kind++) {
         kept += Math.min(kinds.get(kind).getCount(), parts[kind] * hold(kinds.get(kind), perSlot));
      }

      return kept;
   }

   private static int leftOver(List<ItemStack> kinds, int[] parts) {
      int total = 0;
      int ingredients = 0;

      for (int kind = 0; kind < parts.length; kind++) {
         total += kinds.get(kind).getCount();
         ingredients += parts[kind];
      }

      return total - servings(kinds, parts) * ingredients;
   }

   public static <T> StationRecipes.Choice<T> choose(
      List<StationRecipes.Candidate<T>> candidates, List<ItemStack> kinds, int slots, Identifier wanted, Identifier found, boolean overflow
   ) {
      List<StationRecipes.Choice<T>> held = new ArrayList<>();
      List<StationRecipes.Choice<T>> spilt = new ArrayList<>();

      for (StationRecipes.Candidate<T> candidate : candidates) {
         List<Ingredient> ingredients = candidate.ingredients();
         if (!ingredients.isEmpty() && ingredients.size() <= slots && Cookable.all(ingredients)) {
            int[] parts = parts(ingredients, kinds);
            if (parts != null) {
               boolean fits = fits(kinds, parts);
               (fits ? held : spilt).add(new StationRecipes.Choice<>(candidate, parts, fits));
            }
         }
      }

      Comparator<StationRecipes.Choice<T>> picked = Comparator.comparing(choice -> !choice.candidate().id().equals(wanted));
      if (!held.isEmpty()) {
         return held.stream()
            .min(picked.thenComparing((first, second) -> rank(kinds, found, (StationRecipes.Choice<T>)first, (StationRecipes.Choice<T>)second)))
            .orElseThrow();
      } else {
         return overflow && !spilt.isEmpty() ? spilt.stream().min(picked.thenComparingInt(choice -> -kept(kinds, choice.parts()))).orElseThrow() : null;
      }
   }

   private static <T> int rank(List<ItemStack> kinds, Identifier found, StationRecipes.Choice<T> first, StationRecipes.Choice<T> second) {
      int overFirst = leftOver(kinds, first.parts());
      int overSecond = leftOver(kinds, second.parts());
      if (overFirst == 0 != (overSecond == 0)) {
         return overFirst == 0 ? -1 : 1;
      } else {
         int sizeFirst = first.candidate().ingredients().size();
         int sizeSecond = second.candidate().ingredients().size();
         int servingsFirst = servings(kinds, first.parts());
         int servingsSecond = servings(kinds, second.parts());
         if (overFirst == 0 && sizeFirst != sizeSecond) {
            return sizeSecond - sizeFirst;
         } else if (servingsFirst != servingsSecond) {
            return servingsSecond - servingsFirst;
         } else {
            boolean foundFirst = first.candidate().id().equals(found);
            if (foundFirst != second.candidate().id().equals(found)) {
               return foundFirst ? -1 : 1;
            } else {
               return overFirst != overSecond ? overFirst - overSecond : sizeSecond - sizeFirst;
            }
         }
      }
   }

   public static List<ItemStack> lay(SlotStorage slots, List<ItemStack> kinds, int[] parts) {
      return lay(slots, kinds, parts, Integer.MAX_VALUE);
   }

   public static List<ItemStack> lay(SlotStorage slots, List<ItemStack> kinds, int[] parts, int perSlot) {
      int size = slots.size();
      int[] kindAt = new int[size];
      Arrays.fill(kindAt, -1);
      int[] placed = new int[kinds.size()];

      for (int slot = 0; slot < size; slot++) {
         ItemStack there = slots.get(slot);

         for (int kind = 0; kind < kinds.size() && !there.isEmpty(); kind++) {
            if (placed[kind] < parts[kind] && ItemStack.isSameItemSameComponents(there, kinds.get(kind))) {
               kindAt[slot] = kind;
               placed[kind]++;
               break;
            }
         }
      }

      int free = 0;

      for (int kind = 0; kind < kinds.size(); kind++) {
         while (placed[kind] < parts[kind]) {
            while (kindAt[free] >= 0) {
               free++;
            }

            kindAt[free] = kind;
            placed[kind]++;
         }
      }

      List<ItemStack> rest = new ArrayList<>();
      int[] left = new int[kinds.size()];
      int[] partsLeft = (int[])parts.clone();

      for (int kind = 0; kind < kinds.size(); kind++) {
         ItemStack stack = kinds.get(kind);
         left[kind] = Math.min(stack.getCount(), parts[kind] * hold(stack, perSlot));
         if (left[kind] < stack.getCount()) {
            rest.add(stack.copyWithCount(stack.getCount() - left[kind]));
         }
      }

      for (int slot = 0; slot < size; slot++) {
         int kind = kindAt[slot];
         ItemStack laid = ItemStack.EMPTY;
         if (kind >= 0) {
            int share = (left[kind] + partsLeft[kind] - 1) / partsLeft[kind];
            laid = kinds.get(kind).copyWithCount(share);
            left[kind] -= share;
            partsLeft[kind]--;
         }

         if (!ItemStack.matches(slots.get(slot), laid)) {
            slots.set(slot, laid);
         }
      }

      return rest;
   }

   public static StationRecipes.Filled fill(Inventory inventory, List<Ingredient> ingredients, List<ItemStack> kinds, int slots, int sets) {
      return fill(inventory, ingredients, kinds, slots, sets, Integer.MAX_VALUE);
   }

   public static StationRecipes.Filled fill(Inventory inventory, List<Ingredient> ingredients, List<ItemStack> kinds, int slots, int sets, int perSlot) {
      if (!ingredients.isEmpty() && ingredients.size() <= slots && Cookable.all(ingredients)) {
         for (ItemStack kind : kinds) {
            if (ingredients.stream().noneMatch(ingredient -> ingredient.test(kind))) {
               return null;
            }
         }

         List<ItemStack> now = kinds;
         int[] parts = null;

         int done;
         for (done = 0; done < sets; done++) {
            int[] from = new int[ingredients.size()];
            List<ItemStack> more = new ArrayList<>();
            now.forEach(kind -> more.add(kind.copy()));

            for (int i = 0; i < from.length; i++) {
               from[i] = source(inventory, ingredients.get(i), now, from, i);
               if (from[i] < 0) {
                  break;
               }

               add(more, inventory.getItem(from[i]).copyWithCount(1));
            }

            int[] laid = Arrays.stream(from).anyMatch(slotx -> slotx < 0) ? null : parts(ingredients, more);
            if (laid == null || !fits(more, laid, perSlot)) {
               break;
            }

            for (int slot : from) {
               inventory.removeItem(slot, 1);
            }

            now = more;
            parts = laid;
         }

         return parts == null ? null : new StationRecipes.Filled(now, parts, done);
      } else {
         return null;
      }
   }

   private static int source(Inventory inventory, Ingredient ingredient, List<ItemStack> held, int[] taken, int index) {
      int any = -1;

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (!stack.isEmpty() && ingredient.test(stack)) {
            int wanted = 1;

            for (int earlier = 0; earlier < index; earlier++) {
               wanted += taken[earlier] == slot ? 1 : 0;
            }

            if (stack.getCount() >= wanted) {
               if (held.stream().anyMatch(kind -> ItemStack.isSameItemSameComponents(kind, stack))) {
                  return slot;
               }

               if (any < 0) {
                  any = slot;
               }
            }
         }
      }

      return any;
   }

   public record Candidate<T>(T recipe, Identifier id, List<Ingredient> ingredients) {
      public static <T> StationRecipes.Candidate<T> of(T recipe, Identifier id, List<Ingredient> ingredients) {
         return new StationRecipes.Candidate<>(recipe, id, ingredients.stream().filter(ingredient -> !RecipeParts.isGap(ingredient)).toList());
      }
   }

   public record Choice<T>(StationRecipes.Candidate<T> candidate, int[] parts, boolean fits) {
   }

   public record Filled(List<ItemStack> kinds, int[] parts, int sets) {
   }
}
