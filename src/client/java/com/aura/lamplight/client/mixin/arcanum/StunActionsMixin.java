package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.StunClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class StunActionsMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunAttack(CallbackInfoReturnable<Boolean> cir) {
        if (StunClient.active()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunContinue(boolean down, CallbackInfo ci) {
        if (StunClient.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunUse(CallbackInfo ci) {
        if (StunClient.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunPick(CallbackInfo ci) {
        if (StunClient.active()) {
            ci.cancel();
        }
    }
}
