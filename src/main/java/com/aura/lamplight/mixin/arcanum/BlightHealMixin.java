package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.CombatFlourishHandler;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class BlightHealMixin {

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float lamplight$blight(final float amount) {
        return CombatFlourishHandler.modifyHealing((LivingEntity) (Object) this, amount);
    }
}
