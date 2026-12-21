package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
   @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
   private void stations$guardStation(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
      InteractionResult result = StationsClientRuntime.beforeUseBlock(player, hand, hit);
      if (result != null) {
         cir.setReturnValue(result);
      }
   }

   @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
   private void stations$heldStation(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (player instanceof LocalPlayer local) {
         InteractionResult result = StationsClientRuntime.onUseItem(local, hand);
         if (result != null) {
            cir.setReturnValue(result);
         }
      }
   }

   @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
   private void stations$entityStation(Player player, Entity entity, EntityHitResult hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      stations$openEntity(player, entity, hand, cir);
   }

   @Unique
   private static void stations$openEntity(Player player, Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (player instanceof LocalPlayer local) {
         InteractionResult result = StationsClientRuntime.onInteractEntity(local, hand, entity);
         if (result != null) {
            cir.setReturnValue(result);
         }
      }
   }

   @Inject(method = "useItemOn", at = @At("RETURN"))
   private void stations$endUse(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
      StationsClientRuntime.afterUseBlock(player, hand, hit, (InteractionResult)cir.getReturnValue());
   }
}
