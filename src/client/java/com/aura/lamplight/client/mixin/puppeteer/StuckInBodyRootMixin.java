package com.aura.lamplight.client.mixin.puppeteer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StuckInBodyLayer.class)
public abstract class StuckInBodyRootMixin {

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"))
    private void puppeteer$pushRoot(final CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) final PoseStack poseStack) {
        poseStack.pushPose();
        ((RenderLayer<?, ?>) (Object) this).getParentModel().root().translateAndRotate(poseStack);
    }

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("RETURN"))
    private void puppeteer$popRoot(final CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) final PoseStack poseStack) {
        poseStack.popPose();
    }
}
