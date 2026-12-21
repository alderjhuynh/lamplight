package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelEventHandler.class)
abstract class LevelEventHandlerMixin {
   @Shadow
   @Final
   private ClientLevel level;

   @Inject(method = "levelEvent", at = @At("HEAD"), cancellable = true)
   private void stations$holdEvent(int type, BlockPos pos, int data, CallbackInfo callback) {
      if (Motions.get().onLevelEvent(this.level, pos, () -> ((LevelEventHandler)(Object)this).levelEvent(type, pos, data))) {
         callback.cancel();
      }
   }
}
