package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.StunClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class StunMouseHandlerMixin {

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunNoLooking(final double timeDelta, final CallbackInfo ci) {
        if (StunClient.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunNoScroll(final long handle, final double xoffset, final double yoffset, final CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() == null && StunClient.active()) {
            ci.cancel();
        }
    }
}
