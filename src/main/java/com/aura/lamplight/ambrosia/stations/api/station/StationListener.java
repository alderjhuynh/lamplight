package com.aura.lamplight.ambrosia.stations.api.station;

import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public interface StationListener {
   default void onOpen(StationContext station, Player player) {
   }

   default void onClose(StationContext station, Player player) {
   }

   default boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
      return true;
   }

   default boolean mayTake(StationContext station, Player player, SlotRef slot) {
      return true;
   }

   default boolean mayPour(StationContext station, Player player, String from, String to, TankContents liquid) {
      return true;
   }

   default void onSlotChanged(StationContext station, SlotRef slot) {
   }

   default void onTaken(StationContext station, Player player, SlotRef slot, ItemStack stack) {
   }

   default void onPoured(StationContext station, Player player, String from, String to, TankContents poured) {
   }

   default void onControlChanged(StationContext station, Player player, String control, float value) {
   }

   default void onButton(StationContext station, Player player, String control) {
   }

   default void onPoseChanged(StationContext station, Player player, SlotRef slot, ItemPose pose) {
   }

   default void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
   }

   default void onEffect(StationContext station, Identifier effect, String node, CompoundTag data) {
   }
}
