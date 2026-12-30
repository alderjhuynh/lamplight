package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ability.DodgeRoll;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class RollMouseHandlerMixin {

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollNoLooking(final double timeDelta, final CallbackInfo ci) {
        if (DodgeRoll.locksInput()) {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollNoScroll(final long handle, final double xoffset, final double yoffset, final CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() == null && DodgeRoll.locksInput()) {
            ci.cancel();
        }
    }
}
