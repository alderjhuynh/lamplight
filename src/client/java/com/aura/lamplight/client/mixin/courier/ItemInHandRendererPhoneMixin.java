package com.aura.lamplight.client.mixin.courier;

import com.aura.lamplight.courier.client.phone.PhonePose;
import com.aura.lamplight.courier.client.phone.PhoneRenderer;
import com.aura.lamplight.courier.client.phone.PhoneScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemInHandRenderer.class, priority = 900)
public abstract class ItemInHandRendererPhoneMixin {

	@Shadow
	private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector collector, int light, float inverseArmHeight,
			float attack, HumanoidArm arm) {
	}

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void lamplight$submitPhone(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand,
			float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector collector,
			int light, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (hand != InteractionHand.OFF_HAND || player != mc.player || !(mc.gui.screen() instanceof PhoneScreen phone)) {
			return;
		}
		HumanoidArm arm = player.getMainArm().getOpposite();
		boolean right = arm == HumanoidArm.RIGHT;
		float side = right ? 1.0F : -1.0F;
		float open = phone.easedOpen();

		if (!player.isInvisible()) {
			poseStack.pushPose();
			poseStack.translate(side * PhonePose.ARM_X, PhonePose.ARM_Y, PhonePose.ARM_Z);
			this.renderPlayerArm(poseStack, collector, light, 1.0F - open, 0.0F, arm);
			poseStack.popPose();
		}
		PhoneRenderer.submit(poseStack, collector, right, open, phone.tiltYaw(), phone.tiltPitch(), phone.caseColor());
		ci.cancel();
	}
}
