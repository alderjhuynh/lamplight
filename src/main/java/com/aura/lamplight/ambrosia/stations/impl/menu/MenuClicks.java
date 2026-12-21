package com.aura.lamplight.ambrosia.stations.impl.menu;

import com.aura.lamplight.ambrosia.stations.api.station.MenuBinding;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MenuClicks {
   public static final int OUTSIDE = -999;

   private MenuClicks() {
   }

   public static int slotOf(AbstractContainerMenu menu, MenuBinding binding, Inventory inventory, StationAction.Target target) {
      if (target instanceof StationAction.Target.Station station) {
         int slot = binding.menuSlot(menu, station.slot().group(), station.slot().index());
         return slot < 0 ? -1 : checked(menu, slot);
      } else if (target instanceof StationAction.Target.Output output) {
         Integer slot = binding.outputs().get(output.output());
         return slot == null ? -1 : checked(menu, slot);
      } else {
         return target instanceof StationAction.Target.Inventory inv ? inventorySlot(menu, inventory, inv.index()) : -1;
      }
   }

   public static int inventorySlot(AbstractContainerMenu menu, Inventory inventory, int index) {
      for (Slot slot : menu.slots) {
         if (slot.container == inventory && slot.getContainerSlot() == index) {
            return slot.index;
         }
      }

      return -1;
   }

   private static int checked(AbstractContainerMenu menu, int slot) {
      return isStationSlot(menu, slot) ? slot : -1;
   }

   public static boolean isStationSlot(AbstractContainerMenu menu, int slot) {
      if (slot >= 0 && slot < menu.slots.size()) {
         Slot shown = menu.getSlot(slot);
         return !(shown.container instanceof Inventory) && shown.isActive();
      } else {
         return false;
      }
   }

   public static List<MenuClicks.Click> of(AbstractContainerMenu menu, MenuBinding binding, Inventory inventory, StationAction action) {
      List<MenuClicks.Click> clicks = new ArrayList<>();
      if (action instanceof StationAction.Click click) {
         if (click.kind() == StationAction.ClickKind.PUT_AWAY) {
            return putAway(menu, inventory);
         }

         if (click.target() instanceof StationAction.Target.Inventory inv && inv.index() == 40 && inventorySlot(menu, inventory, 40) < 0) {
            return offhand(menu, inventory, click.kind(), click.button());
         }

         int slot = slotOf(menu, binding, inventory, click.target());
         if (slot < 0) {
            return clicks;
         }
         ContainerInput type = switch (click.kind()) {
            case QUICK_MOVE, SPILL -> ContainerInput.QUICK_MOVE;
            case PICKUP_ALL -> ContainerInput.PICKUP_ALL;
            default -> ContainerInput.PICKUP;
         };
         clicks.add(new MenuClicks.Click(slot, click.kind() == StationAction.ClickKind.PICKUP_ALL ? 0 : click.button(), type));
      } else if (action instanceof StationAction.Spread spread) {
         int kind = spread.button() != 1 && spread.button() != 2 ? 0 : spread.button();
         List<Integer> slots = new ArrayList<>();

         for (StationAction.Target target : spread.targets()) {
            int slot = slotOf(menu, binding, inventory, target);
            if (slot >= 0 && !slots.contains(slot)) {
               slots.add(slot);
            }
         }

         if (slots.isEmpty()) {
            return clicks;
         }

         clicks.add(new MenuClicks.Click(-999, AbstractContainerMenu.getQuickcraftMask(0, kind), ContainerInput.QUICK_CRAFT));

         for (int slot : slots) {
            clicks.add(new MenuClicks.Click(slot, AbstractContainerMenu.getQuickcraftMask(1, kind), ContainerInput.QUICK_CRAFT));
         }

         clicks.add(new MenuClicks.Click(-999, AbstractContainerMenu.getQuickcraftMask(2, kind), ContainerInput.QUICK_CRAFT));
      }

      return clicks;
   }

   public static List<MenuClicks.Click> offhand(AbstractContainerMenu menu, Inventory inventory, StationAction.ClickKind kind, int button) {
      List<MenuClicks.Click> clicks = new ArrayList<>();
      int free = freeSlot(menu, inventory);
      ItemStack held = inventory.getItem(40);
      ItemStack carried = menu.getCarried();
      if (free >= 0 && (!held.isEmpty() || !carried.isEmpty())) {
         MenuClicks.Click swap = new MenuClicks.Click(free, 40, ContainerInput.SWAP);
         if (kind == StationAction.ClickKind.QUICK_MOVE) {
            if (!held.isEmpty()) {
               clicks.add(swap);
               clicks.add(new MenuClicks.Click(free, 0, ContainerInput.QUICK_MOVE));
               clicks.add(swap);
            }
         } else if (kind == StationAction.ClickKind.PICKUP) {
            if (carried.isEmpty()) {
               clicks.add(swap);
               clicks.add(new MenuClicks.Click(free, 0, ContainerInput.PICKUP));
            } else if (held.isEmpty()) {
               clicks.add(new MenuClicks.Click(free, 0, ContainerInput.PICKUP));
               clicks.add(swap);
            } else if (ItemStack.isSameItemSameComponents(held, carried)) {
               clicks.add(swap);
               clicks.add(new MenuClicks.Click(free, button == 1 ? 1 : 0, ContainerInput.PICKUP));
               clicks.add(swap);
            } else {
               clicks.add(new MenuClicks.Click(free, 0, ContainerInput.PICKUP));
               clicks.add(swap);
               clicks.add(new MenuClicks.Click(free, 0, ContainerInput.PICKUP));
            }
         }

         return clicks;
      } else {
         return clicks;
      }
   }

   public static int freeSlot(AbstractContainerMenu menu, Inventory inventory) {
      for (int i = 9; i < 45; i++) {
         int index = i % 36;
         if (inventory.getItem(index).isEmpty()) {
            int slot = inventorySlot(menu, inventory, index);
            if (slot >= 0) {
               return slot;
            }
         }
      }

      return -1;
   }

   public static List<MenuClicks.Click> putAway(AbstractContainerMenu menu, Inventory inventory) {
      List<MenuClicks.Click> clicks = new ArrayList<>();
      ItemStack carried = menu.getCarried();
      if (carried.isEmpty()) {
         return clicks;
      }

      int left = carried.getCount();
      List<Integer> order = new ArrayList<>();

      for (int i = 0; i < 9; i++) {
         order.add(i);
      }

      for (int i = 9; i < 36; i++) {
         order.add(i);
      }

      for (int index : order) {
         ItemStack there = inventory.getItem(index);
         if (left > 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, carried)) {
            int room = Math.min(there.getMaxStackSize(), inventory.getMaxStackSize()) - there.getCount();
            int slot = inventorySlot(menu, inventory, index);
            if (room > 0 && slot >= 0) {
               clicks.add(new MenuClicks.Click(slot, 0, ContainerInput.PICKUP));
               left -= room;
            }
         }
      }

      for (int index : order) {
         if (left > 0 && inventory.getItem(index).isEmpty()) {
            int slot = inventorySlot(menu, inventory, index);
            if (slot >= 0) {
               clicks.add(new MenuClicks.Click(slot, 0, ContainerInput.PICKUP));
               left = 0;
            }
         }
      }

      return clicks;
   }

   public record Click(int slot, int button, ContainerInput type) {
   }
}
