package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusInput;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.UiSounds;
import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

final class HandItems {
   static int lastTaken;

   private HandItems() {
   }

   static boolean lay(ClientStation station, NodeInstance node, LocalPlayer player) {
      return lay(station, node, player, player.getInventory().getSelectedSlot());
   }

   static boolean lay(ClientStation station, NodeInstance node, LocalPlayer player, int slot) {
      return lay(station, node, player, slot, 1) > 0;
   }

   static int lay(ClientStation station, NodeInstance node, LocalPlayer player, int slot, int count) {
      Inventory inventory = player.getInventory();
      if (!inventory.getItem(slot).isEmpty()
         && player.containerMenu.getCarried().isEmpty()
         && slot != station.lockedSlot()
         && station.perform(new StationAction.Click(new StationAction.Target.Inventory(slot), 0, StationAction.ClickKind.PICKUP))) {
         int laid = 0;

         while (laid < count) {
            ItemStack carried = player.containerMenu.getCarried();
            if (carried.isEmpty()) {
               break;
            }

            int button = carried.getMaxStackSize() == 1 ? 0 : 1;
            int before = carried.getCount();
            boolean done = station.itemClick(node.id(), carried, button, false);
            if (!done) {
               StationAction.Target target = FocusInput.itemTarget(station, node.definition());
               done = target != null
                  && !(target instanceof StationAction.Target.Output)
                  && station.perform(new StationAction.Click(target, button, StationAction.ClickKind.PICKUP));
               if (done && laid == 0) {
                  UiSounds.putDown(node.worldPosition());
               }
            }

            if (!done) {
               break;
            }

            laid++;
            ItemStack after = player.containerMenu.getCarried();
            if (!after.isEmpty() && after.getCount() >= before) {
               break;
            }
         }

         if (!player.containerMenu.getCarried().isEmpty()) {
            station.perform(new StationAction.Click(new StationAction.Target.Inventory(slot), 0, StationAction.ClickKind.PICKUP));
         }

         return laid;
      } else {
         return 0;
      }
   }

   static boolean take(ClientStation station, NodeInstance node, LocalPlayer player) {
      return takeInto(station, node, player) >= 0;
   }

   static ItemStack itemAtNode(ClientStation station, NodeInstance node) {
      StationAction.Target target = FocusInput.itemTarget(station, node.definition());
      return target == null ? ItemStack.EMPTY : itemAt(station, target);
   }

   static int takeInto(ClientStation station, NodeInstance node, LocalPlayer player) {
      if (!player.containerMenu.getCarried().isEmpty()) {
         return -1;
      } else {
         StationAction.Target target = FocusInput.itemTarget(station, node.definition());
         Inventory inventory = player.getInventory();
         int into = target == null ? -1 : roomFor(station, inventory, itemAt(station, target));
         lastTaken = target == null ? 0 : itemAt(station, target).getCount();
         if (target != null
            && into >= 0
            && !itemAt(station, target).isEmpty()
            && station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.PICKUP))) {
            UiSounds.pickUp(node.worldPosition());
            station.perform(new StationAction.Click(new StationAction.Target.Inventory(into), 0, StationAction.ClickKind.PICKUP));
            return into;
         } else {
            return -1;
         }
      }
   }

   static NodeInstance zoneItem(ClientStation station, NodeInstance zone, Vector3f palm) {
      String group = zone.definition().dropZone().orElse(null);
      if (group != null && station.scene() != null) {
         NodeInstance best = null;
         float bestDistance = Float.MAX_VALUE;
         Vector3f at = new Vector3f();

         for (NodeInstance node : station.scene().nodes()) {
            if (!node.definition().slot().isEmpty() && node.isEnabled()) {
               SlotRef slot = node.definition().slot().get().slot();
               if (slot.group().equals(group) && !station.state().getItem(slot).isEmpty()) {
                  float distance = node.matrix().transformPosition(at.zero()).distanceSquared(palm);
                  if (distance < bestDistance) {
                     best = node;
                     bestDistance = distance;
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   static int roomFor(ClientStation station, Inventory inventory, ItemStack stack) {
      if (stack.isEmpty()) {
         return -1;
      }

      for (int slot = 0; slot < 36; slot++) {
         ItemStack there = inventory.getItem(slot);
         if (slot != station.lockedSlot()
            && ItemStack.isSameItemSameComponents(there, stack)
            && there.getCount() + stack.getCount() <= Math.min(there.getMaxStackSize(), inventory.getMaxStackSize())) {
            return slot;
         }
      }

      for (int slot = 0; slot < 36; slot++) {
         if (inventory.getItem(slot).isEmpty() && slot != inventory.getSelectedSlot() && slot != station.lockedSlot()) {
            return slot;
         }
      }

      int selected = inventory.getSelectedSlot();
      return inventory.getItem(selected).isEmpty() && selected != station.lockedSlot() ? selected : -1;
   }

   static void emptyCursor(ClientStation station, LocalPlayer player) {
      ItemStack carried = player.containerMenu.getCarried();
      int into = roomFor(station, player.getInventory(), carried);
      if (into >= 0) {
         station.perform(new StationAction.Click(new StationAction.Target.Inventory(into), 0, StationAction.ClickKind.PICKUP));
      }
   }

   static boolean mayTake(ClientStation station, NodeInstance node, ItemStack stack) {
      StationAction.Target target = FocusInput.itemTarget(station, node.definition());
      if (target != null && !(target instanceof StationAction.Target.Output)) {
         ItemStack there = itemAt(station, target);
         return there.isEmpty() || ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize();
      } else {
         return false;
      }
   }

   static boolean wouldTake(ClientStation station, NodeInstance node, ItemStack stack) {
      return !mayTake(station, node, stack)
         ? false
         : !(
            FocusInput.itemTarget(station, node.definition()) instanceof StationAction.Target.Station slot
               && !MenuSession.get().mayPlace(station, slot.slot(), stack)
         );
   }

   static boolean moveInInventory(ClientStation station, LocalPlayer player, int from, int to, int count) {
      Inventory inventory = player.getInventory();
      ItemStack source = inventory.getItem(from);
      ItemStack target = inventory.getItem(to);
      boolean whole = count >= source.getCount();
      boolean same = ItemStack.isSameItemSameComponents(source, target);
      if (from != to
         && !source.isEmpty()
         && player.containerMenu.getCarried().isEmpty()
         && from != station.lockedSlot()
         && to != station.lockedSlot()
         && (target.isEmpty() || same || whole)
         && (!same || target.getCount() < target.getMaxStackSize())) {
         if (!station.perform(new StationAction.Click(new StationAction.Target.Inventory(from), 0, StationAction.ClickKind.PICKUP))) {
            return false;
         }

         if (!whole && (same || target.isEmpty())) {
            for (int i = 0; i < count && !player.containerMenu.getCarried().isEmpty(); i++) {
               station.perform(new StationAction.Click(new StationAction.Target.Inventory(to), 1, StationAction.ClickKind.PICKUP));
            }
         } else {
            station.perform(new StationAction.Click(new StationAction.Target.Inventory(to), 0, StationAction.ClickKind.PICKUP));
         }

         if (!player.containerMenu.getCarried().isEmpty()) {
            station.perform(new StationAction.Click(new StationAction.Target.Inventory(from), 0, StationAction.ClickKind.PICKUP));
         }

         return true;
      } else {
         return false;
      }
   }

   private static ItemStack itemAt(ClientStation station, StationAction.Target target) {
      if (target instanceof StationAction.Target.Station slot) {
         return station.state().getItem(slot.slot());
      } else {
         return target instanceof StationAction.Target.Output output ? station.state().getOutput(output.output()) : ItemStack.EMPTY;
      }
   }
}
