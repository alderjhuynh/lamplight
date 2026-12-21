package com.aura.lamplight.ambrosia.stations.api.client;

import net.minecraft.nbt.CompoundTag;

@FunctionalInterface
public interface EffectHandler {
   void play(StationView var1, String var2, CompoundTag var3);
}
