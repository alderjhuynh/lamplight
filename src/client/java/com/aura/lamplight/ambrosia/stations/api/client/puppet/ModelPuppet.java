package com.aura.lamplight.ambrosia.stations.api.client.puppet;

import com.aura.lamplight.ambrosia.stations.api.client.ModelWork;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

public interface ModelPuppet {
   void frame(ModelPuppet.Moment var1, PuppetPose var2);

   default boolean work(ModelWork work) {
      return false;
   }

   default boolean cancelWork(ModelWork work) {
      return false;
   }

   default void removed() {
   }

   @FunctionalInterface
   interface Factory {
      ModelPuppet create(BlockPos var1, AbstractClientPlayer var2);
   }

   record Moment(
      StationView station,
      AbstractClientPlayer player,
      float seconds,
      Vec3 feet,
      float yaw,
      boolean leaving,
      ItemStack carried,
      Vector3fc pointed,
      boolean local
   ) {
   }
}
