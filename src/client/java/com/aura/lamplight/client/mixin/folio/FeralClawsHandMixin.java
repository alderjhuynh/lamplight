package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.claws.ClawRenderer;
import com.aura.lamplight.folio.client.claws.ClawVisual;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class FeralClawsHandMixin {
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void lamplight$clawedHand(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords,
                                      final Identifier skinTexture, final ModelPart arm, final boolean hasSleeve,
                                      final CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        ClawVisual claws = ClawVisual.of(mc.player, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (claws == null) {
            return;
        }
        PlayerModel model = (PlayerModel) ((LivingEntityRenderer<?, ?, ?>) (Object) this).getModel();
        boolean right = arm == model.rightArm;
        poseStack.pushPose();
        arm.translateAndRotate(poseStack);
        ClawRenderer.submit(poseStack, collector, lightCoords, claws.slim(), right, claws.grow());
        poseStack.popPose();
    }
}
