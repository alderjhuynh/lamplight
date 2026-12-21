package com.aura.lamplight.ambrosia.stations.impl.action;

import com.aura.lamplight.ambrosia.stations.api.state.ControlSpec;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ActionHandler {
   private static final int MAX_TAKE_ALL = 64;
   private static final Map<Player, Integer> TAKEN_FROM = new WeakHashMap<>();

   private ActionHandler() {
   }

   public static boolean apply(StationContext station, StationLogic logic, Player player, StationAction action) {
      if (action instanceof StationAction.Click click) {
         return click(station, logic, player, click);
      } else if (action instanceof StationAction.Spread spread) {
         return spread(station, logic, player, spread);
      } else if (action instanceof StationAction.SetControl set) {
         return setControl(station, logic, player, set);
      } else if (action instanceof StationAction.Press press) {
         return press(station, logic, player, press);
      } else if (action instanceof StationAction.Pour pour) {
         return pour(station, logic, player, pour);
      } else if (action instanceof StationAction.Place place) {
         return place(station, logic, player, place);
      } else if (action instanceof StationAction.Pose pose) {
         return pose(station, logic, player, pose);
      } else if (action instanceof StationAction.Custom custom) {
         logic.onCustomAction(station, player, custom.action(), custom.data());
         return true;
      } else {
         return false;
      }
   }

   public static boolean movesItems(StationAction action) {
      return action instanceof StationAction.Click || action instanceof StationAction.Spread || action instanceof StationAction.Place;
   }

   public static ItemStack carried(Player player) {
      return player.inventoryMenu.getCarried();
   }

   private static void setCarried(Player player, ItemStack stack) {
      player.inventoryMenu.setCarried(stack.isEmpty() ? ItemStack.EMPTY : stack);
   }

   private static boolean click(StationContext station, StationLogic logic, Player player, StationAction.Click click) {
      if (click.button() != 0 && click.button() != 1) {
         return false;
      } else if (click.kind() == StationAction.ClickKind.PUT_AWAY) {
         return putAway(player);
      } else if (click.target() instanceof StationAction.Target.Output output) {
         return clickOutput(station, logic, player, output.output(), click.kind());
      } else {
         ActionHandler.Slot slot = slot(station, logic, player, click.target());
         if (slot == null) {
            return false;
         }

         return switch (click.kind()) {
            case PICKUP -> pickup(slot, player, click.button());
            case QUICK_MOVE -> quickMove(station, logic, player, slot);
            case PICKUP_ALL -> pickupAll(station, logic, player);
            case PUT_AWAY -> putAway(player);
            case SPILL -> spill(station, player, slot);
         };
      }
   }

   private static boolean spill(StationContext station, Player player, ActionHandler.Slot slot) {
      ItemStack stack = slot.get().copy();
      if (!stack.isEmpty() && slot.inStation() && slot.mayPickup()) {
         ItemStack fell = stack.copy();
         player.getInventory().add(stack);
         if (!stack.isEmpty() && !station.level().isClientSide()) {
            Direction front = station.facing();
            double x = station.pos().getX() + 0.5 + front.getStepX() * 0.7;
            double y = station.pos().getY() + 0.3;
            double z = station.pos().getZ() + 0.5 + front.getStepZ() * 0.7;
            ItemEntity dropped = new ItemEntity(station.level(), x, y, z, stack.copy(), front.getStepX() * 0.08, 0.1, front.getStepZ() * 0.08);
            dropped.setDefaultPickUpDelay();
            station.level().addFreshEntity(dropped);
            stack.setCount(0);
         }

         slot.set(ItemStack.EMPTY);
         slot.taken(fell);
         return true;
      } else {
         return false;
      }
   }

   private static boolean pickup(ActionHandler.Slot slot, Player player, int button) {
      ItemStack carried = carried(player).copy();
      ItemStack stack = slot.get().copy();
      if (stack.isEmpty()) {
         if (!carried.isEmpty() && slot.mayPlace(carried)) {
            int count = Math.min(button == 0 ? carried.getCount() : 1, slot.limit(carried));
            slot.set(carried.split(count));
            setCarried(player, carried);
            return true;
         } else {
            return false;
         }
      } else {
         if (!slot.mayPickup()) {
            return false;
         }

         if (carried.isEmpty()) {
            int count = button == 0 ? stack.getCount() : (stack.getCount() + 1) / 2;
            ItemStack taken = stack.split(count);
            setCarried(player, taken);
            slot.set(stack);
            slot.taken(taken);
            if (slot instanceof ActionHandler.InventorySlot inventory && stack.isEmpty()) {
               TAKEN_FROM.put(player, inventory.index());
            } else {
               TAKEN_FROM.remove(player);
            }

            return true;
         } else if (ItemStack.isSameItemSameComponents(stack, carried)) {
            if (!slot.mayPlace(carried)) {
               return false;
            }

            int room = slot.limit(stack) - stack.getCount();
            int count = Math.min(button == 0 ? carried.getCount() : 1, room);
            if (count <= 0) {
               return false;
            }

            stack.grow(count);
            carried.shrink(count);
            slot.set(stack);
            setCarried(player, carried);
            return true;
         } else if (slot.mayPlace(carried) && carried.getCount() <= slot.limit(carried)) {
            slot.set(carried);
            setCarried(player, stack);
            slot.taken(stack);
            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean quickMove(StationContext station, StationLogic logic, Player player, ActionHandler.Slot slot) {
      ItemStack stack = slot.get().copy();
      if (!stack.isEmpty() && slot.mayPickup()) {
         int before = stack.getCount();
         if (slot.inStation()) {
            player.getInventory().add(stack);
         } else {
            moveIntoStation(station, logic, player, stack);
         }

         if (stack.getCount() == before) {
            return false;
         }

         slot.set(stack);
         slot.taken(stack.copyWithCount(before - stack.getCount()));
         return true;
      } else {
         return false;
      }
   }

   private static void moveIntoStation(StationContext station, StationLogic logic, Player player, ItemStack stack) {
      List<ActionHandler.Slot> slots = stationSlots(station, logic, player);
      slots.removeIf(ActionHandler.Slot::isPlaced);

      for (boolean emptyPass : new boolean[]{false, true}) {
         for (ActionHandler.Slot target : slots) {
            if (stack.isEmpty()) {
               return;
            }

            ItemStack there = target.get();
            if (there.isEmpty() == emptyPass && target.mayPlace(stack) && (emptyPass || ItemStack.isSameItemSameComponents(there, stack))) {
               int moved = Math.min(target.limit(stack) - there.getCount(), stack.getCount());
               if (moved > 0) {
                  target.set(emptyPass ? stack.copyWithCount(moved) : there.copyWithCount(there.getCount() + moved));
                  stack.shrink(moved);
               }
            }
         }
      }
   }

   private static boolean pickupAll(StationContext station, StationLogic logic, Player player) {
      ItemStack carried = carried(player).copy();
      if (carried.isEmpty()) {
         return false;
      }

      List<ActionHandler.Slot> slots = new ArrayList<>(stationSlots(station, logic, player));
      slots.removeIf(ActionHandler.Slot::isPlaced);
      int locked = lockedSlot(station, player);

      for (int i = 0; i < 36; i++) {
         if (i != locked) {
            slots.add(new ActionHandler.InventorySlot(player.getInventory(), i));
         }
      }

      boolean changed = false;

      for (boolean fullPass : new boolean[]{false, true}) {
         for (ActionHandler.Slot slot : slots) {
            if (carried.getCount() >= carried.getMaxStackSize()) {
               break;
            }

            ItemStack there = slot.get();
            if (!there.isEmpty()
               && ItemStack.isSameItemSameComponents(there, carried)
               && slot.mayPickup()
               && there.getCount() >= there.getMaxStackSize() == fullPass) {
               int taken = Math.min(there.getCount(), carried.getMaxStackSize() - carried.getCount());
               carried.grow(taken);
               slot.set(there.getCount() > taken ? there.copyWithCount(there.getCount() - taken) : ItemStack.EMPTY);
               slot.taken(there.copyWithCount(taken));
               changed = true;
            }
         }
      }

      setCarried(player, carried);
      return changed;
   }

   private static boolean spread(StationContext station, StationLogic logic, Player player, StationAction.Spread spread) {
      ItemStack carried = carried(player).copy();
      if (!carried.isEmpty() && !spread.targets().isEmpty() && (spread.button() == 0 || spread.button() == 1)) {
         Set<StationAction.Target> seen = new HashSet<>();
         List<ActionHandler.Slot> slots = new ArrayList<>();

         for (StationAction.Target target : spread.targets()) {
            ActionHandler.Slot slot = target instanceof StationAction.Target.Output ? null : slot(station, logic, player, target);
            if (slot == null || !seen.add(target)) {
               return false;
            }

            ItemStack there = slot.get();
            if (slot.mayPlace(carried) && (there.isEmpty() || ItemStack.isSameItemSameComponents(there, carried))) {
               slots.add(slot);
            }
         }

         if (slots.isEmpty()) {
            return false;
         }

         int each = spread.button() == 0 ? Math.max(1, carried.getCount() / slots.size()) : 1;
         boolean changed = false;

         for (ActionHandler.Slot slot : slots) {
            if (carried.isEmpty()) {
               break;
            }

            ItemStack there = slot.get();
            int moved = Math.min(Math.min(each, carried.getCount()), slot.limit(carried) - there.getCount());
            if (moved > 0) {
               slot.set(there.isEmpty() ? carried.copyWithCount(moved) : there.copyWithCount(there.getCount() + moved));
               carried.shrink(moved);
               changed = true;
            }
         }

         setCarried(player, carried);
         return changed;
      } else {
         return false;
      }
   }

   private static boolean putAway(Player player) {
      ItemStack carried = carried(player);
      if (carried.isEmpty()) {
         return false;
      } else {
         Integer from = TAKEN_FROM.remove(player);
         if (from != null && player.getInventory().getItem(from).isEmpty()) {
            player.getInventory().setItem(from, carried);
            setCarried(player, ItemStack.EMPTY);
            return true;
         } else {
            int before = carried.getCount();
            ItemStack rest = carried.copy();
            player.getInventory().add(rest);
            setCarried(player, rest);
            return rest.getCount() < before;
         }
      }
   }

   private static boolean clickOutput(StationContext station, StationLogic logic, Player player, String output, StationAction.ClickKind kind) {
      if (!station.type().schema().outputs().contains(output)) {
         return false;
      }

      StationState state = station.state();
      if (kind == StationAction.ClickKind.QUICK_MOVE) {
         boolean took = false;

         for (int i = 0; i < 64; i++) {
            ItemStack shown = state.getOutput(output);
            if (shown.isEmpty() || !canFitWhole(player, shown)) {
               break;
            }

            ItemStack result = logic.takeOutput(station, player, output);
            if (result.isEmpty()) {
               break;
            }

            took = true;
            ItemStack rest = result.copy();
            player.getInventory().add(rest);
            if (!rest.isEmpty()) {
               player.drop(rest, false);
            }

            logic.updateOutputs(station);
            if (!ItemStack.isSameItemSameComponents(state.getOutput(output), shown)) {
               break;
            }
         }

         return took;
      } else {
         if (kind != StationAction.ClickKind.PICKUP) {
            return false;
         }

         ItemStack shown = state.getOutput(output);
         ItemStack carried = carried(player);
         if (!shown.isEmpty()
            && (carried.isEmpty() || ItemStack.isSameItemSameComponents(carried, shown) && carried.getCount() + shown.getCount() <= carried.getMaxStackSize())) {
            ItemStack result = logic.takeOutput(station, player, output);
            if (result.isEmpty()) {
               return false;
            }

            setCarried(player, carried.isEmpty() ? result.copy() : carried.copyWithCount(carried.getCount() + result.getCount()));
            logic.updateOutputs(station);
            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean place(StationContext station, StationLogic logic, Player player, StationAction.Place action) {
      StationSchema.SlotGroup group = placedGroup(station, action.slot());
      ItemPose pose = action.pose().sanitized();
      ItemStack carried = carried(player).copy();
      if (group != null && pose != null && !carried.isEmpty() && station.state().getItem(action.slot()).isEmpty()) {
         ActionHandler.Slot slot = new ActionHandler.StationSlot(station, logic, player, group, action.slot());
         if (!slot.mayPlace(carried)) {
            return false;
         }

         station.state().setPose(action.slot(), checkedSupport(station, group, action.slot(), pose));
         int limit = slot.limit(carried);
         slot.set(carried.split(action.count() > 0 ? Math.min(limit, action.count()) : limit));
         setCarried(player, carried);
         return true;
      } else {
         return false;
      }
   }

   private static boolean pose(StationContext station, StationLogic logic, Player player, StationAction.Pose action) {
      StationSchema.SlotGroup group = placedGroup(station, action.slot());
      ItemPose pose = action.pose().sanitized();
      if (group != null && pose != null && !station.state().getItem(action.slot()).isEmpty() && logic.mayTake(station, player, action.slot())) {
         ItemPose checked = checkedSupport(station, group, action.slot(), pose);
         station.state().setPose(action.slot(), checked);
         logic.onPoseChanged(station, player, action.slot(), checked);
         return true;
      } else {
         return false;
      }
   }

   private static StationSchema.SlotGroup placedGroup(StationContext station, SlotRef ref) {
      StationSchema.SlotGroup group = station.type().schema().slotGroups().get(ref.group());
      return group != null && group.rules().handPlaced() && ref.index() < group.size() ? group : null;
   }

   private static ItemPose checkedSupport(StationContext station, StationSchema.SlotGroup group, SlotRef ref, ItemPose pose) {
      int on = pose.on();
      boolean there = on >= 0 && on < group.size() && on != ref.index() && !station.state().getItem(group.ref(on)).isEmpty();
      return there ? pose : pose.standingOn(-1);
   }

   private static void bringDown(StationState state, StationSchema.SlotGroup group, SlotRef gone) {
      ItemPose pose = state.getPose(gone);
      state.setPose(gone, null);
      if (pose != null) {
         for (int i = 0; i < group.size(); i++) {
            SlotRef above = group.ref(i);
            ItemPose standing = state.getPose(above);
            if (standing != null && standing.on() == gone.index()) {
               lower(state, group, above, standing.y() - pose.y());
               state.setPose(above, state.getPose(above).standingOn(pose.on()));
            }
         }
      }
   }

   private static void lower(StationState state, StationSchema.SlotGroup group, SlotRef item, float pixels) {
      state.setPose(item, state.getPose(item).raised(-pixels));

      for (int i = 0; i < group.size(); i++) {
         SlotRef above = group.ref(i);
         ItemPose standing = state.getPose(above);
         if (standing != null && standing.on() == item.index()) {
            lower(state, group, above, pixels);
         }
      }
   }

   private static boolean setControl(StationContext station, StationLogic logic, Player player, StationAction.SetControl action) {
      ControlSpec spec = station.type().schema().controls().get(action.control());
      if (spec != null && !spec.isButton() && !spec.isLocked() && Float.isFinite(action.value())) {
         StationState state = station.state();
         float before = state.getControl(action.control());
         state.setControl(action.control(), action.value());
         float after = state.getControl(action.control());
         if (after != before) {
            logic.onControlChanged(station, player, action.control(), after);
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean press(StationContext station, StationLogic logic, Player player, StationAction.Press action) {
      ControlSpec spec = station.type().schema().controls().get(action.control());
      if (spec != null && spec.isButton() && !spec.isLocked()) {
         logic.onButton(station, player, action.control());
         return true;
      } else {
         return false;
      }
   }

   private static boolean pour(StationContext station, StationLogic logic, Player player, StationAction.Pour action) {
      TankSpec fromSpec = station.type().schema().tanks().get(action.from());
      TankSpec toSpec = station.type().schema().tanks().get(action.to());
      if (fromSpec != null && toSpec != null && !action.from().equals(action.to()) && action.amount() >= 1) {
         StationState state = station.state();
         TankContents from = state.getTank(action.from());
         TankContents to = state.getTank(action.to());
         int amount = Math.min(Math.min(action.amount(), from.amount()), toSpec.capacity() - to.amount());
         if (amount <= 0) {
            return false;
         }

         TankContents part = from.take(amount);

         for (TankContents.Portion portion : part.portions()) {
            if (!toSpec.accepts().test(portion.liquid())) {
               return false;
            }
         }

         if (!logic.mayPour(station, player, action.from(), action.to(), part)) {
            return false;
         }

         state.setTank(action.from(), from.minus(part));
         state.setTank(action.to(), to.plus(part));
         logic.onPoured(station, player, action.from(), action.to(), part);
         return true;
      } else {
         return false;
      }
   }

   public static void returnItems(StationContext station, StationLogic logic, Player player, boolean lastUser) {
      boolean present = player != null && player.isAlive() && !(player instanceof ServerPlayer serverPlayer && serverPlayer.hasDisconnected());
      if (player != null) {
         ItemStack carried = carried(player);
         Integer from = TAKEN_FROM.remove(player);
         if (!carried.isEmpty()) {
            setCarried(player, ItemStack.EMPTY);
            if (present && from != null && player.getInventory().getItem(from).isEmpty()) {
               player.getInventory().setItem(from, carried);
            } else {
               give(station, player, carried, present);
            }
         }
      }

      if (lastUser) {
         StationState state = station.state();
         station.type().schema().slotGroups().values().stream().filter(group -> group.rules().returnOnClose()).forEach(group -> {
            for (int i = 0; i < group.size(); i++) {
               SlotRef ref = group.ref(i);
               ItemStack stack = state.getItem(ref);
               if (!stack.isEmpty()) {
                  state.setItem(ref, ItemStack.EMPTY);
                  give(station, player, stack, present);
               }
            }
         });
         station.type().schema().tanks().forEach((name, spec) -> {
            if (!spec.keep()) {
               state.setTank(name, spec.initial());
            }
         });
         logic.updateOutputs(station);
      }
   }

   private static void give(StationContext station, Player player, ItemStack stack, boolean present) {
      if (present) {
         player.getInventory().placeItemBackInInventory(stack);
      } else {
         Containers.dropItemStack(station.level(), station.pos().getX() + 0.5, station.pos().getY() + 1.0, station.pos().getZ() + 0.5, stack);
      }
   }

   private static ActionHandler.Slot slot(StationContext station, StationLogic logic, Player player, StationAction.Target target) {
      if (target instanceof StationAction.Target.Station stationSlot) {
         SlotRef ref = stationSlot.slot();
         StationSchema.SlotGroup group = station.type().schema().slotGroups().get(ref.group());
         return group != null && ref.index() < group.size() ? new ActionHandler.StationSlot(station, logic, player, group, ref) : null;
      } else if (!(target instanceof StationAction.Target.Inventory inventory)) {
         return null;
      } else {
         int index = inventory.index();
         return index >= 0 && index < 36 && index != lockedSlot(station, player) ? new ActionHandler.InventorySlot(player.getInventory(), index) : null;
      }
   }

   public static int lockedSlot(StationContext station, Player player) {
      return station.heldHand().map(hand -> HeldFrame.inventorySlot(player, hand)).orElse(-1);
   }

   private static List<ActionHandler.Slot> stationSlots(StationContext station, StationLogic logic, Player player) {
      List<ActionHandler.Slot> slots = new ArrayList<>();

      for (StationSchema.SlotGroup group : station.type().schema().slotGroups().values()) {
         for (int i = 0; i < group.size(); i++) {
            slots.add(new ActionHandler.StationSlot(station, logic, player, group, group.ref(i)));
         }
      }

      return slots;
   }

   private static boolean canFitWhole(Player player, ItemStack stack) {
      Inventory inventory = player.getInventory();
      int room = 0;

      for (int i = 0; i < 36; i++) {
         ItemStack there = inventory.getItem(i);
         if (there.isEmpty()) {
            room += stack.getMaxStackSize();
         } else if (ItemStack.isSameItemSameComponents(there, stack)) {
            room += there.getMaxStackSize() - there.getCount();
         }

         if (room >= stack.getCount()) {
            return true;
         }
      }

      return false;
   }

   private record InventorySlot(Inventory inventory, int index) implements ActionHandler.Slot {
      @Override
      public ItemStack get() {
         return this.inventory.getItem(this.index);
      }

      @Override
      public void set(ItemStack stack) {
         this.inventory.setItem(this.index, stack.isEmpty() ? ItemStack.EMPTY : stack);
      }

      @Override
      public int limit(ItemStack stack) {
         return stack.getMaxStackSize();
      }

      @Override
      public boolean mayPlace(ItemStack stack) {
         return true;
      }

      @Override
      public boolean mayPickup() {
         return true;
      }

      @Override
      public boolean inStation() {
         return false;
      }
   }

   private interface Slot {
      ItemStack get();

      void set(ItemStack var1);

      int limit(ItemStack var1);

      boolean mayPlace(ItemStack var1);

      boolean mayPickup();

      boolean inStation();

      default boolean isPlaced() {
         return false;
      }

      default void taken(ItemStack stack) {
      }
   }

   private record StationSlot(StationContext station, StationLogic logic, Player player, StationSchema.SlotGroup group, SlotRef ref)
      implements ActionHandler.Slot {
      @Override
      public ItemStack get() {
         return this.station.state().getItem(this.ref);
      }

      @Override
      public void set(ItemStack stack) {
         this.station.state().setItem(this.ref, stack);
         if (stack.isEmpty() && this.group.rules().handPlaced()) {
            ActionHandler.bringDown(this.station.state(), this.group, this.ref);
         }

         this.logic.onSlotChanged(this.station, this.ref);
         this.logic.updateOutputs(this.station);
      }

      @Override
      public int limit(ItemStack stack) {
         return Math.min(this.group.rules().limitFor(stack), this.station.state().storageLimit(this.ref, stack));
      }

      @Override
      public boolean mayPlace(ItemStack stack) {
         return this.group.rules().accepts().test(stack)
            && this.station.state().storageAccepts(this.ref, stack)
            && this.logic.mayPlace(this.station, this.player, this.ref, stack);
      }

      @Override
      public boolean mayPickup() {
         return this.logic.mayTake(this.station, this.player, this.ref);
      }

      @Override
      public boolean inStation() {
         return true;
      }

      @Override
      public boolean isPlaced() {
         return this.group.rules().handPlaced();
      }

      @Override
      public void taken(ItemStack stack) {
         this.logic.onTaken(this.station, this.player, this.ref, stack);
      }
   }
}
