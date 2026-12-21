package com.aura.lamplight.ambrosia.stations.impl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public interface EntityData {
   CompoundTag stations$data(boolean var1);

   void stations$clearStations();

   Entity stations$worker();

   void stations$setWorker(Entity var1);

   float stations$holdYaw();

   void stations$setHoldYaw(float var1);

   static EntityData of(Entity entity) {
      return (EntityData)entity;
   }
}
