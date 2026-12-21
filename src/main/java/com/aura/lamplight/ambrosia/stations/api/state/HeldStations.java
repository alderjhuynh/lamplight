package com.aura.lamplight.ambrosia.stations.api.state;

import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class HeldStations {
   public static final String KEY = "lamplight:station";

   private HeldStations() {
   }

   public static boolean hasState(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.copyTag().getCompound("lamplight:station").isPresent();
   }

   public static StationState state(ItemStack stack, StationType type, Provider registries) {
      StationState state = new StationState(type.schema());
      load(stack, state, registries);
      return state;
   }

   public static void load(ItemStack stack, StationState state, Provider registries) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data != null) {
         data.copyTag().getCompound("lamplight:station").ifPresent(saved -> state.load(saved, registries));
      }
   }

   public static void save(ItemStack stack, StationState state, Provider registries) {
      CompoundTag saved = state.save(registries);
      CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("lamplight:station", saved));
   }

   public static void clear(ItemStack stack) {
      if (hasState(stack)) {
         CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove("lamplight:station"));
      }
   }
}
