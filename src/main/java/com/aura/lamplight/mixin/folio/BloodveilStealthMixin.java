package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.server.BloodveilState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class BloodveilStealthMixin {
    @Inject(method = "canBeSeenByAnyone", at = @At("HEAD"), cancellable = true)
    private void lamplight$bloodveilStealth(final CallbackInfoReturnable<Boolean> cir) {
        if (BloodveilState.isVeiled((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
