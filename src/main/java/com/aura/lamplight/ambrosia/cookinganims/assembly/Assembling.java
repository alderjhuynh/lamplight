package com.aura.lamplight.ambrosia.cookinganims.assembly;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class Assembling {
   private Assembling() {
   }

   public static Optional<AssemblyRecipes.Assembly> dishOf(List<ItemStack> layers, Level level) {
      return dishOf(layers, level, null);
   }

   public static Optional<AssemblyRecipes.Assembly> dishOf(List<ItemStack> layers, Level level, Identifier picked) {
      List<AssemblyRecipes.Assembly> all = AssemblyRecipes.all();

      for (AssemblyRecipes.Assembly dish : all) {
         if (dish.id().equals(picked) && makes(dish, layers, level)) {
            return Optional.of(dish);
         }
      }

      for (AssemblyRecipes.Assembly dish : all) {
         if (makes(dish, layers, level)) {
            return Optional.of(dish);
         }
      }

      return Optional.empty();
   }

   private static boolean makes(AssemblyRecipes.Assembly dish, List<ItemStack> layers, Level level) {
      return AssemblyRecipes.assign(dish, layers, true) != null && make(dish, layers, level, 1).rounds() > 0;
   }

   public static Assembling.Made make(AssemblyRecipes.Assembly dish, List<ItemStack> layers, Level level, int most) {
      List<ItemStack> left = new ArrayList<>();
      layers.forEach(layerx -> left.add(layerx.copy()));
      List<ItemStack> dishes = new ArrayList<>();
      List<ItemStack> leftovers = new ArrayList<>();
      int[] taken = AssemblyRecipes.assign(dish, left, true);

      int rounds;
      for (rounds = 0; taken != null && rounds < most && left.stream().noneMatch(ItemStack::isEmpty); rounds++) {
         AssemblyGrid grid = new AssemblyGrid(dish, left, taken);
         if (!dish.recipe().matches(grid.input(), level)) {
            break;
         }

         ItemStack made = dish.recipe().assemble(grid.input());
         if (made.isEmpty()) {
            break;
         }

         NonNullList<ItemStack> remainders = dish.recipe().getRemainingItems(grid.input());

         for (int layer = 0; layer < left.size(); layer++) {
            ItemStack stack = left.get(layer);
            ItemStack remainder = leftOf(stack, grid.remainder(remainders, AssemblyGrid.slot(dish, taken, layer)));
            stack.shrink(1);
            if (!remainder.isEmpty()) {
               if (stack.isEmpty()) {
                  left.set(layer, remainder.copy());
               } else if (ItemStack.isSameItemSameComponents(stack, remainder) && stack.getCount() + remainder.getCount() <= stack.getMaxStackSize()) {
                  stack.grow(remainder.getCount());
               } else {
                  leftovers.add(remainder.copy());
               }
            }
         }

         add(dishes, made);
      }

      for (int layer = 0; layer < left.size(); layer++) {
         ItemStack stack = left.get(layer);
         if (!stack.isEmpty() && !ItemStack.isSameItemSameComponents(stack, layers.get(layer))) {
            leftovers.add(stack);
            left.set(layer, ItemStack.EMPTY);
         }
      }

      return new Assembling.Made(dishes, left, leftovers, rounds);
   }

   private static ItemStack leftOf(ItemStack layer, ItemStack remainder) {
      return remainder.isEmpty() && layer.is(Items.POTION) ? new ItemStack(Items.GLASS_BOTTLE) : remainder;
   }

   private static void add(List<ItemStack> stacks, ItemStack stack) {
      for (ItemStack there : stacks) {
         if (ItemStack.isSameItemSameComponents(there, stack)) {
            there.grow(stack.getCount());
            return;
         }
      }

      stacks.add(stack.copy());
   }

   public record Made(List<ItemStack> dishes, List<ItemStack> layers, List<ItemStack> leftovers, int rounds) {
   }
}
