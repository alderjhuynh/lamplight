package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityPoses;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin {
   @Inject(
      method = "prepareModel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = Shift.AFTER),
      require = 0
   )
   private void stations$entityPose(Submit<?> submit, CallbackInfo ci) {
      EntityPoses.get().pose(submit.state(), submit.model());
   }

   @Inject(method = "prepareModel", at = @At("RETURN"), require = 0)
   private void stations$endEntityPose(Submit<?> submit, CallbackInfo ci) {
      EntityPoses.get().endPose();
   }
}
