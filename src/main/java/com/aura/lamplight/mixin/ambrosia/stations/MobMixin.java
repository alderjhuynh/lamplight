package com.aura.lamplight.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.EntityKeep;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
abstract class MobMixin {
   @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
   private void stations$holdStill(CallbackInfo ci) {
      if (EntityKeep.holdStill((Mob)(Object)this)) {
         ci.cancel();
      }
   }
}
