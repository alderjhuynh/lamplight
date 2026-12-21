package com.aura.lamplight.ambrosia.stations.impl;

import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public final class EntityKeep {
   static final float HEAD_TURN = 50.0F;
   public static volatile ToDoubleFunction<Entity> clientHold = entity -> Double.NaN;

   private EntityKeep() {
   }

   public static float heldBody(Mob mob) {
      if (mob.level().isClientSide()) {
         return (float)clientHold.applyAsDouble(mob);
      }

      EntityData data = EntityData.of(mob);
      return data.stations$worker() != null ? data.stations$holdYaw() : Float.NaN;
   }

   public static boolean holdStill(Mob mob) {
      EntityData data = EntityData.of(mob);
      Entity worker = data.stations$worker();
      if (worker == null) {
         return false;
      } else if (worker.isAlive() && !worker.isRemoved() && worker.level() == mob.level()) {
         mob.getNavigation().stop();
         mob.setXxa(0.0F);
         mob.setYya(0.0F);
         mob.setZza(0.0F);
         mob.setSpeed(0.0F);
         mob.setJumping(false);
         float body = data.stations$holdYaw();
         mob.setYRot(body);
         mob.setYBodyRot(body);
         mob.getLookControl().setLookAt(worker, 10.0F, mob.getMaxHeadXRot());
         mob.getLookControl().tick();
         mob.setYHeadRot(Mth.rotateIfNecessary(mob.getYHeadRot(), body, 50.0F));
         return true;
      } else {
         EntityData.of(mob).stations$setWorker(null);
         return false;
      }
   }

   public static void dropAll(Entity entity) {
      if (entity.level() instanceof ServerLevel level) {
         CompoundTag stations = EntityData.of(entity).stations$data(false);
         if (stations != null && !stations.isEmpty()) {
            RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);

            for (String id : stations.keySet()) {
               CompoundTag slots = stations.getCompoundOrEmpty(id).getCompoundOrEmpty("slots");

               for (String group : slots.keySet()) {
                  ListTag list = slots.getListOrEmpty(group);

                  for (int i = 0; i < list.size(); i++) {
                     ItemStack stack = ItemStack.OPTIONAL_CODEC.parse(ops, list.getCompoundOrEmpty(i)).result().orElse(ItemStack.EMPTY);
                     if (!stack.isEmpty()) {
                        entity.spawnAtLocation(level, stack);
                     }
                  }
               }
            }

            EntityData.of(entity).stations$clearStations();
         }
      }
   }
}
