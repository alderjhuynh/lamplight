package com.aura.lamplight.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.EntityData;
import com.aura.lamplight.ambrosia.stations.impl.EntityKeep;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class EntityMixin implements EntityData {
   @Unique
   private CompoundTag stations$data;
   @Unique
   private Entity stations$worker;
   @Unique
   private float stations$holdYaw;

   @Override
   public CompoundTag stations$data(boolean create) {
      if (this.stations$data == null && create) {
         this.stations$data = new CompoundTag();
      }

      return this.stations$data;
   }

   @Override
   public void stations$clearStations() {
      this.stations$data = null;
   }

   @Override
   public Entity stations$worker() {
      return this.stations$worker;
   }

   @Override
   public void stations$setWorker(Entity worker) {
      this.stations$worker = worker;
   }

   @Override
   public float stations$holdYaw() {
      return this.stations$holdYaw;
   }

   @Override
   public void stations$setHoldYaw(float yaw) {
      this.stations$holdYaw = yaw;
   }

   @Inject(method = "saveWithoutId", at = @At("RETURN"))
   private void stations$saveStations(ValueOutput output, CallbackInfo ci) {
      if (this.stations$data != null && !this.stations$data.isEmpty()) {
         output.store("lamplight:stations", CompoundTag.CODEC, this.stations$data.copy());
      }
   }

   @Inject(method = "load", at = @At("TAIL"))
   private void stations$loadStations(ValueInput input, CallbackInfo ci) {
      this.stations$data = input.read("lamplight:stations", CompoundTag.CODEC).<CompoundTag>map(CompoundTag::copy).orElse(null);
   }

   @Inject(method = "setRemoved", at = @At("HEAD"))
   private void stations$dropStations(RemovalReason reason, CallbackInfo ci) {
      if (reason.shouldDestroy() && this.stations$data != null) {
         EntityKeep.dropAll((Entity)(Object)this);
      }
   }
}
