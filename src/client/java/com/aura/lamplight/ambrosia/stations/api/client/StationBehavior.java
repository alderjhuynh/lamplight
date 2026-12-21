package com.aura.lamplight.ambrosia.stations.api.client;

import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public interface StationBehavior {
   default void onSceneReady(StationView view) {
   }

   default void onOpen(StationView view) {
   }

   default void onClose(StationView view) {
   }

   default void tick(StationView view) {
   }

   default boolean holdsBlock(StationView view) {
      return false;
   }

   default void frame(StationView view, float deltaSeconds) {
   }

   default void onStateChanged(StationView view, StationState.Changes changes) {
   }

   default void onEvent(StationView view, SceneEvent event) {
   }

   default boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
      return false;
   }

   default boolean onHandGrip(StationView view, InteractionHand hand, String node) {
      return false;
   }

   default boolean wantsHand(StationView view, InteractionHand hand) {
      return false;
   }

   default boolean onHandLetGo(StationView view, InteractionHand hand, ItemStack stack) {
      return false;
   }

   default boolean onScroll(StationView view, String node, double amount) {
      return false;
   }

   default boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
      return false;
   }

   default boolean onChar(StationView view, char character, int modifiers) {
      return false;
   }

   default boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
      return false;
   }

   default boolean onInventoryClick(StationView view, int slot, ItemStack stack, int button, boolean shift) {
      return shift && this.onInventoryShiftClick(view, slot, stack);
   }

   default void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
   }

   default void onMenuOpened(StationView view) {
   }

   default void onMenuRefused(StationView view, MenuRefusal why) {
   }

   @FunctionalInterface
   interface Factory {
      StationBehavior create(StationView var1);
   }
}
