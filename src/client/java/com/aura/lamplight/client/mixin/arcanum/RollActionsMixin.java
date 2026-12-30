package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ability.DodgeRoll;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class RollActionsMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollAttack(CallbackInfoReturnable<Boolean> cir) {
        if (DodgeRoll.locksInput()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollContinue(boolean down, CallbackInfo ci) {
        if (DodgeRoll.locksInput()) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollUse(CallbackInfo ci) {
        if (DodgeRoll.locksInput()) {
            ci.cancel();
        }
    }

    @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollPick(CallbackInfo ci) {
        if (DodgeRoll.locksInput()) {
            ci.cancel();
        }
    }
}
