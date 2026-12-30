package com.aura.lamplight.client.mixin.puppeteer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ParrotOnShoulderLayer.class)
public abstract class ParrotShoulderAnimationMixin {

    @WrapOperation(
        method = "submitOnShoulder",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"
        )
    )
    private void puppeteer$followAnimatedBody(final PoseStack poseStack, final float x, final float y,
        final float z, final Operation<Void> original) {
        PlayerModel model = ((RenderLayer<AvatarRenderState, PlayerModel>) (Object) this).getParentModel();
        model.root().translateAndRotate(poseStack);
        model.body.translateAndRotate(poseStack);
        original.call(poseStack, x, -1.5F, z);
    }
}
