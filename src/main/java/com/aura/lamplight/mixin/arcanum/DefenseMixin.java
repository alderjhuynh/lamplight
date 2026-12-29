package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.DefenseHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntity.class)
public abstract class DefenseMixin {

    @WrapMethod(method = "getDamageAfterMagicAbsorb")
    private float lamplight$defenses(final DamageSource source, final float damage, final Operation<Float> original) {
        float reduced = original.call(source, damage);
        return (Object) this instanceof ServerPlayer player ? DefenseHandler.apply(player, source, reduced) : reduced;
    }
}
