package com.aura.lamplight.client.mixin.picturesque.tpcam.fabric;

import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LocalPlayer.class, priority = 1500)
class LocalPlayerMixin {
   @Shadow
   private ClientInput input;

   @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = Shift.AFTER))
   private void aiStep(CallbackInfo ci) {
      Tpcam.getInstance().getInputHandler().updateMovementInput(this.input);
      Tpcam.getInstance().updatePlayerRotations();
   }
}
