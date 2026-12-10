package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.effect.DamageEffectHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class HurtInterceptMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void folio$interceptHurt(
        final ServerLevel level,
        final DamageSource source,
        final float damage,
        final CallbackInfoReturnable<Boolean> cir
    ) {
        if (DamageEffectHooks.intercept(level, (LivingEntity) (Object) this, source, damage)) {
            cir.setReturnValue(false);
        }
    }
}
