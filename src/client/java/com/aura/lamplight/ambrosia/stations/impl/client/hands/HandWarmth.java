package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

final class HandWarmth {
   private static final double FELT_WITHIN = 0.75;
   private static final int EVERY = 24;
   private static final int FADES_OVER = 240;
   private static final int FRESH_AFTER = 60;
   private static final float FAINTEST = 0.4F;
   private static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("farmersdelight", "heat_sources"));
   private static final int[] NEAR_FOR = new int[InteractionHand.values().length];
   private static final int[] AWAY_FOR = new int[InteractionHand.values().length];
   private static final int[] NEXT = new int[InteractionHand.values().length];

   private HandWarmth() {
   }

   static void tick(Level level, InteractionHand hand, HandPose pose) {
      int i = hand.ordinal();
      double distance = pose != null && level != null ? nearestFire(level, pose.position()) : Double.MAX_VALUE;
      if (distance > 0.75) {
         if (++AWAY_FOR[i] >= 60) {
            NEAR_FOR[i] = 0;
         }

         NEXT[i] = 0;
      } else {
         AWAY_FOR[i] = 0;
         NEAR_FOR[i]++;
         if (--NEXT[i] <= 0) {
            NEXT[i] = 24;
            float fade = 1.0F - Math.min(1.0F, NEAR_FOR[i] / 240.0F);
            float close = (float)(1.0 - distance / 0.75);
            Hands.feel(hand, HandFeel.WARMTH, fade * (0.4F + 0.6F * close));
         }
      }
   }

   private static double nearestFire(Level level, Vec3 palm) {
      BlockPos centre = BlockPos.containing(palm);
      MutableBlockPos pos = new MutableBlockPos();
      double best = Double.MAX_VALUE;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
               pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
               if (isFire(level.getBlockState(pos))) {
                  double x = Math.max(Math.max(pos.getX() - palm.x, 0.0), palm.x - pos.getX() - 1.0);
                  double y = Math.max(Math.max(pos.getY() - palm.y, 0.0), palm.y - pos.getY() - 1.0);
                  double z = Math.max(Math.max(pos.getZ() - palm.z, 0.0), palm.z - pos.getZ() - 1.0);
                  best = Math.min(best, Math.sqrt(x * x + y * y + z * z));
               }
            }
         }
      }

      return best;
   }

   private static boolean isFire(BlockState state) {
      return !state.isAir() && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))
         ? state.getBlock() instanceof AbstractFurnaceBlock && state.hasProperty(BlockStateProperties.LIT)
            || state.is(BlockTags.CAMPFIRES)
            || state.is(BlockTags.FIRE)
            || state.is(Blocks.LAVA)
            || state.is(Blocks.MAGMA_BLOCK)
            || state.is(HEAT_SOURCES)
         : false;
   }
}
