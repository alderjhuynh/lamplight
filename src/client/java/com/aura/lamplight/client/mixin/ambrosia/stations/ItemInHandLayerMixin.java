package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
   @Inject(
      method = "submitArmWithItem",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = Shift.AFTER)
   )
   private void stations$holdCarried(
      ArmedEntityRenderState state,
      ItemStackRenderState item,
      ItemStack stack,
      HumanoidArm arm,
      PoseStack poseStack,
      SubmitNodeCollector collector,
      int packedLight,
      CallbackInfo ci
   ) {
      BodyAnimator.get().holdCarried(state, stack, arm, poseStack);
   }

   @Inject(
      method = "submitArmWithItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
      ),
      require = 0
   )
   private void stations$heldSize(
      ArmedEntityRenderState state,
      ItemStackRenderState item,
      ItemStack stack,
      HumanoidArm arm,
      PoseStack poseStack,
      SubmitNodeCollector collector,
      int packedLight,
      CallbackInfo ci
   ) {
      float size = BodyAnimator.get().puppetHeldSize(state) * Motions.get().held(state, arm);
      if (size != 1.0F) {
         poseStack.scale(size, size, size);
      }
   }
}
