package com.aura.lamplight.ambrosia.stations.api.state;

import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.EntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public final class EntityStations {
   public static final String KEY = "lamplight:stations";

   private EntityStations() {
   }

   public static boolean hasState(Entity entity, StationType type) {
      CompoundTag all = EntityData.of(entity).stations$data(false);
      return all != null && all.getCompound(type.id().toString()).isPresent();
   }

   public static StationState state(Entity entity, StationType type) {
      StationState state = new StationState(type.schema());
      load(entity, type, state);
      return state;
   }

   public static void load(Entity entity, StationType type, StationState state) {
      CompoundTag all = EntityData.of(entity).stations$data(false);
      if (all != null) {
         all.getCompound(type.id().toString()).ifPresent(saved -> state.load(saved, entity.registryAccess()));
      }
   }

   public static void save(Entity entity, StationType type, StationState state) {
      EntityData.of(entity).stations$data(true).put(type.id().toString(), state.save(entity.registryAccess()));
   }

   public static void clear(Entity entity, StationType type) {
      CompoundTag all = EntityData.of(entity).stations$data(false);
      if (all != null) {
         all.remove(type.id().toString());
      }
   }
}
