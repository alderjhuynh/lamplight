package com.aura.lamplight.ambrosia.stations.impl.server;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.phys.Vec3;

final class SeatMount {
   private static final double HIPS_OVER_MOUNT = 0.4;
   private final ItemDisplay entity;
   private final Vec3 surface;

   private SeatMount(ItemDisplay entity, Vec3 surface) {
      this.entity = entity;
      this.surface = surface;
   }

   static SeatMount sit(ServerLevel level, ServerPlayer player, Vec3 surface) {
      ItemDisplay entity = new ItemDisplay(EntityTypes.ITEM_DISPLAY, level) {
         public boolean shouldBeSaved() {
            return false;
         }
      };
      entity.setPos(surface.x, surface.y - 0.4, surface.z);
      if (!level.addFreshEntity(entity)) {
         return null;
      } else {
         player.stopRiding();
         if (!player.startRiding(entity, true, true)) {
            entity.discard();
            return null;
         } else {
            return new SeatMount(entity, surface);
         }
      }
   }

   void leave(ServerPlayer player) {
      if (player.getVehicle() == this.entity) {
         player.stopRiding();
         if (player.isAlive() && !player.hasDisconnected()) {
            player.teleportTo(this.surface.x, this.surface.y, this.surface.z);
         }
      }

      this.entity.discard();
   }
}
