package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.BlockLooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CampfireBlockEntity.class)
abstract class CampfireSmokeMixin {
   @Inject(method = "particleTick", at = @At("HEAD"), cancellable = true)
   private static void stations$wait(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire, CallbackInfo ci) {
      if (BlockLooks.any() && BlockLooks.look(pos.asLong(), state) != state) {
         ci.cancel();
      }
   }
}
