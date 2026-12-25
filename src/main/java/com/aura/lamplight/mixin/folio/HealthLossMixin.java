package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({LivingEntity.class, Player.class})
public abstract class HealthLossMixin {

    @WrapMethod(method = "actuallyHurt")
    private void folio$measureHealthLoss(
        final ServerLevel level,
        final DamageSource source,
        final float damage,
        final Operation<Void> original
    ) {
        LivingEntity self = (LivingEntity) (Object) this;
        float before = self.getHealth() + self.getAbsorptionAmount();
        original.call(level, source, damage);
        float lost = before - (self.getHealth() + self.getAbsorptionAmount());
        if (lost > 0.0F) {
            DamageEffectHooks.healthLost(level, self, source, lost);
        }
    }
}
