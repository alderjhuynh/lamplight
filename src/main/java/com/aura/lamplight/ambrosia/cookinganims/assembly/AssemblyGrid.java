package com.aura.lamplight.ambrosia.cookinganims.assembly;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingInput.Positioned;

final class AssemblyGrid {
   private static final int SIZE = 3;
   private final Positioned positioned;

   AssemblyGrid(AssemblyRecipes.Assembly dish, List<ItemStack> layers, int[] taken) {
      NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);

      for (int layer = 0; layer < layers.size(); layer++) {
         items.set(dish.slots()[taken[layer]], layers.get(layer).copyWithCount(1));
      }

      this.positioned = CraftingInput.ofPositioned(3, 3, items);
   }

   CraftingInput input() {
      return this.positioned.input();
   }

   static int slot(AssemblyRecipes.Assembly dish, int[] taken, int layer) {
      return dish.slots()[taken[layer]];
   }

   ItemStack remainder(List<ItemStack> remainders, int slot) {
      int column = slot % 3 - this.positioned.left();
      int row = slot / 3 - this.positioned.top();
      CraftingInput input = this.positioned.input();
      if (column >= 0 && row >= 0 && column < input.width() && row < input.height()) {
         int index = row * input.width() + column;
         return index < remainders.size() ? remainders.get(index) : ItemStack.EMPTY;
      } else {
         return ItemStack.EMPTY;
      }
   }
}
