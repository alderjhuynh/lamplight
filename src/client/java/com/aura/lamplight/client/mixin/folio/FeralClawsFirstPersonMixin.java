package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.FeralClaws;
import com.aura.lamplight.folio.client.SpellbookClientState;
import com.aura.lamplight.folio.client.claws.ClawFirstPerson;
import com.aura.lamplight.puppeteer.fpanims.CastAnimator;
import com.aura.lamplight.puppeteer.fpanims.FpAnimsClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemInHandRenderer.class, priority = 900)
public abstract class FeralClawsFirstPersonMixin {
    @Shadow
    private void renderPlayerArm(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords,
                                 final float inverseArmHeight, final float attackValue, final HumanoidArm arm) {
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void lamplight$clawArms(final AbstractClientPlayer player, final float frameInterp, final float xRot,
                                    final InteractionHand hand, final float attack, final ItemStack itemStack,
                                    final float inverseArmHeight, final PoseStack poseStack,
                                    final SubmitNodeCollector collector, final int lightCoords, final CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player || !FeralClaws.active(mc.player) || player.isScoping() || player.isInvisible()) {
            return;
        }
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (SpellbookClientState.isCasting()
            || CastAnimator.isActive() && CastAnimator.controls(arm)
            || player.isUsingItem() && player.getUsedItemHand() == hand
            || itemStack.has(DataComponents.MAP_ID)) {
            return;
        }
        if (hand == InteractionHand.MAIN_HAND) {
            FpAnimsClient.updateFrameTime();
        }
        poseStack.pushPose();
        if (mc.gameMode != null && mc.gameMode.isDestroying() && hand == InteractionHand.MAIN_HAND) {
            float chop = Mth.sin(Mth.sqrt(attack) * (float) Math.PI);
            poseStack.translate(0.0F, -0.08F * chop, -0.18F * chop);
            poseStack.mulPose(Axis.XP.rotationDegrees(-22.0F * chop));
        }
        ClawFirstPerson.transform(poseStack, arm, hand == InteractionHand.MAIN_HAND);
        this.renderPlayerArm(poseStack, collector, lightCoords, 0.0F, 0.0F, arm);
        poseStack.popPose();
        ci.cancel();
    }
}
