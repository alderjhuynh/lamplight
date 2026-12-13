package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(DamageSource.class)
public class StalkerDamageSourceMixin {

    @WrapMethod(method = "getLocalizedDeathMessage")
    private Component lamplight$stalkerDeath(LivingEntity victim, Operation<Component> original) {
        StalkerNames.enter();
        try {
            return original.call(victim);
        } finally {
            StalkerNames.exit();
        }
    }
}
