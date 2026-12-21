package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class FirstPersonHandsRendererMixin {
   @Shadow
   private float mainHandHeight;
   @Shadow
   private float offHandHeight;

   @Inject(method = "tick", at = @At("TAIL"))
   private void stations$handsAwayAtStation(CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      float shown = 1.0F - FocusController.get().handAway();
      this.mainHandHeight = Math.min(this.mainHandHeight, shown);
      this.offHandHeight = Math.min(this.offHandHeight, shown);
      if (player != null && Motions.get().lowers(player, InteractionHand.MAIN_HAND)) {
         this.mainHandHeight = 0.0F;
      }

      if (player != null && Motions.get().lowers(player, InteractionHand.OFF_HAND)) {
         this.offHandHeight = 0.0F;
      }
   }

   @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true, require = 0)
   private void stations$noHandsAtStation(float partialTicks, PoseStack poseStack, SubmitNodeCollector collector, LocalPlayer player, int light, CallbackInfo ci) {
      if (FocusController.get().isHandGone()) {
         ci.cancel();
      }
   }

   @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true, require = 0)
   private void stations$handInMotion(AbstractClientPlayer who, float partialTicks, float xRot, InteractionHand hand, float swing, ItemStack stack,
         float equipped, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && Motions.get().drawOwnHand(player, hand, stack, poseStack, collector, light)) {
         ci.cancel();
      }
   }

   /* The float arguments of submitArmWithItem, by ordinal: partial ticks, pitch, swing, equip height. */
   @ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3, require = 0)
   private float stations$stowForMotion(float equipped, AbstractClientPlayer who, float partialTicks, float xRot, InteractionHand hand) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player == null ? equipped : Motions.get().stowed(player, hand, equipped);
   }

   @ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
   private float stations$noSwingInMotion(float swing) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && Motions.get().stillsSwing(player) ? 0.0F : swing;
   }

   @ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
   private ItemStack stations$emptyHandsAtStation(ItemStack stack) {
      return !stack.isEmpty() && HandsSession.station() != null && Hands.isActive() ? ItemStack.EMPTY : stack;
   }
}
