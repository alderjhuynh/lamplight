package com.aura.lamplight.ambrosia.stations.impl;

import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class HeldSlotStorage implements SlotStorage {
   private final Supplier<ItemStack> hand;
   private final Function<ItemStack, SlotStorage> slots;
   private final int size;
   @Nullable
   private ItemStack seen;
   @Nullable
   private SlotStorage current;

   private HeldSlotStorage(Supplier<ItemStack> hand, Function<ItemStack, SlotStorage> slots, int size) {
      this.hand = hand;
      this.slots = slots;
      this.size = size;
   }

   public static void bind(StationType type, StationState state, Supplier<ItemStack> hand) {
      type.heldSlots()
         .forEach(
            (group, slots) -> state.bindSlots(
               group, new HeldSlotStorage(hand, (Function<ItemStack, SlotStorage>)slots, type.schema().slotGroups().get(group).size())
            )
         );
   }

   @Nullable
   private SlotStorage current() {
      ItemStack now = this.hand.get();
      if (now != this.seen) {
         this.seen = now;
         this.current = now.isEmpty() ? null : this.slots.apply(now);
      }

      return this.current;
   }

   @Override
   public int size() {
      return this.size;
   }

   @Override
   public ItemStack get(int index) {
      SlotStorage storage = this.current();
      return storage != null && index < storage.size() ? storage.get(index) : ItemStack.EMPTY;
   }

   @Override
   public void set(int index, ItemStack stack) {
      SlotStorage storage = this.current();
      if (storage != null && index < storage.size()) {
         storage.set(index, stack);
      }
   }

   @Override
   public boolean mayPlace(int index, ItemStack stack) {
      SlotStorage storage = this.current();
      return storage != null && index < storage.size() && storage.mayPlace(index, stack);
   }

   @Override
   public int limit(int index, ItemStack stack) {
      SlotStorage storage = this.current();
      return storage != null && index < storage.size() ? storage.limit(index, stack) : 0;
   }
}
