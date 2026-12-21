package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SmoothPass;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @Inject(method = "bobHurt", at = @At("HEAD"))
   private void stations$leanInMotion(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
      float roll = Motions.get().roll();
      if (roll != 0.0F && !FocusController.get().isActive()) {
         poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
      }
   }

   @Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
   private void stations$noOutlineAtStation(CallbackInfoReturnable<Boolean> cir) {
      if (FocusController.get().isActive()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "renderLevel", at = @At(value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"))
   private void stations$overLevel(CallbackInfo ci) {
      SmoothPass.drawOverLevel();
   }

   @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
   private void stations$noHandAtStation(CallbackInfo ci) {
      if (FocusController.get().isHandGone()) {
         ci.cancel();
      }
   }
}
