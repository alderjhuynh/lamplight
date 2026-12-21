package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.aura.lamplight.ambrosia.stations.impl.client.HiddenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;

public final class OpenLight {
   private static final int FULL = 15;

   private OpenLight() {
   }

   public static boolean isOpen(BlockPos pos) {
      return ClearBlocks.hides(pos) || HiddenBlocks.isHidden(pos);
   }

   public static int brightness(BlockAndLightGetter level, LightLayer layer, BlockPos pos) {
      int light = level.getBrightness(layer, pos);
      MutableBlockPos around = new MutableBlockPos();

      for (Direction side : Direction.values()) {
         around.setWithOffset(pos, side);
         boolean fromAbove = layer == LightLayer.SKY && side == Direction.UP;

         while (fromAbove && isOpen(around)) {
            around.move(Direction.UP);
         }

         if (!isOpen(around)) {
            int there = level.getBrightness(layer, around);
            light = Math.max(light, fromAbove && there == 15 ? 15 : there - 1);
         }
      }

      return Math.max(0, light);
   }
}
