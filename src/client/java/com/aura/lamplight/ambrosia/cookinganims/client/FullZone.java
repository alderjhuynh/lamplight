package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema.SlotGroup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

final class FullZone {
   private FullZone() {
   }

   static boolean offer(StationView view, String group, ItemStack stack, int button) {
      if (!isFull(view, group, stack)) {
         return false;
      }

      CompoundTag data = new CompoundTag();
      data.putBoolean("one", button == 1);
      view.sendAction("offer", data);
      return true;
   }

   static boolean isFull(StationView view, String group, ItemStack stack) {
      SlotGroup slots = (SlotGroup)view.state().schema().slotGroups().get(group);
      if (slots != null && !stack.isEmpty() && slots.rules().accepts().test(stack)) {
         for (int i = 0; i < slots.size(); i++) {
            ItemStack there = view.state().getItem(slots.ref(i));
            if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < slots.rules().limitFor(there)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }
}
