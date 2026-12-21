package com.aura.lamplight.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.EntityKeep;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BodyRotationControl.class)
abstract class BodyRotationControlMixin {
   @Shadow
   @Final
   private Mob mob;

   @Inject(method = "clientTick", at = @At("HEAD"), cancellable = true)
   private void stations$keepBody(CallbackInfo ci) {
      float body = EntityKeep.heldBody(this.mob);
      if (!Float.isNaN(body)) {
         this.mob.setYBodyRot(body);
         ci.cancel();
      }
   }
}
