package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StunHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class StunKnockbackMixin {

    @Inject(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunNoKnockback(final double power, final double xd, final double zd,
                                           final DamageSource source, final float damage,
                                           final boolean comesFromEffect, final CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide() && StunHandler.isStunned(self)) {
            ci.cancel();
        }
    }
}
