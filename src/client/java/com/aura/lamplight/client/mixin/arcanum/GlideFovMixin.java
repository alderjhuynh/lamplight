package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ability.GlideCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class GlideFovMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void lamplight$glideFov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
        if (!firstPerson || (Object) this != Minecraft.getInstance().player) {
            return;
        }

        float multiplier = GlideCamera.fovMultiplier();
        if (multiplier != 1.0F) {
            cir.setReturnValue(cir.getReturnValue() * multiplier);
        }
    }
}
