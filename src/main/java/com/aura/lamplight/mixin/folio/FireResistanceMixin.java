package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class FireResistanceMixin {

    @ModifyExpressionValue(
        method = "hurtServer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"
        )
    )
    private boolean folio$fireResistanceTakesReducedDamage(
        final boolean original,
        final ServerLevel level,
        final DamageSource source,
        final float damage
    ) {
        return original && !DamageEffectHooks.isLamplightFire(source);
    }
}
