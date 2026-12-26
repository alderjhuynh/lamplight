package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.wind.SlipstreamClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class WindbowUseMixin {

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void lamplight$keepDrawing(final CallbackInfo ci) {
        if (SlipstreamClient.isDrawing()) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("TAIL"))
    private void lamplight$drawWindbow(final CallbackInfo ci) {
        SlipstreamClient.useOnNothing((Minecraft) (Object) this);
    }
}
