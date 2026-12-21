package com.aura.lamplight.ambrosia.stations.api.state;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public interface SlotStorage {
   int size();

   ItemStack get(int var1);

   void set(int var1, ItemStack var2);

   default boolean mayPlace(int index, ItemStack stack) {
      return true;
   }

   default int limit(int index, ItemStack stack) {
      return Integer.MAX_VALUE;
   }

   static SlotStorage of(final Container container, final int start, final int count) {
      return new SlotStorage() {
         @Override
         public int size() {
            return count;
         }

         @Override
         public ItemStack get(int index) {
            return container.getItem(start + index);
         }

         @Override
         public void set(int index, ItemStack stack) {
            container.setItem(start + index, stack);
            container.setChanged();
         }
      };
   }
}
