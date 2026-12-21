package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
   @Inject(method = "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
   private void stations$tip(AvatarRenderState state, PoseStack poseStack, CallbackInfo ci) {
      BodyAnimator.get().tip(state, poseStack);
   }

   @Inject(method = "shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Z", at = @At("RETURN"), cancellable = true, require = 0)
   private void stations$layers(AvatarRenderState state, CallbackInfoReturnable<Boolean> cir) {
      if (cir.getReturnValueZ() && BodyAnimator.get().drawnFade(state) < 0.98F) {
         cir.setReturnValue(false);
      }
   }
}
