package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.server.PhasewalkState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerPhaseMixin {
    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void lamplight$phasePushOut(final double x, final double z, final CallbackInfo ci) {
        if (PhasewalkState.isPhasing((LocalPlayer) (Object) this)) {
            ci.cancel();
        }
    }
}
