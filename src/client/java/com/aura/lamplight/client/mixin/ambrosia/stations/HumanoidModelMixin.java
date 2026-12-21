package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HumanoidModel.class, priority = 1500)
abstract class HumanoidModelMixin {
   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
   private void stations$stanceAtStation(HumanoidRenderState state, CallbackInfo ci) {
      HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;
      BodyAnimator.get().pose(model, state);
      if (!(model instanceof PlayerModel)) {
         Motions.get().pose(model, state);
      }
   }
}
