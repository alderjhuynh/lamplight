package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArsenalHandler;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public class AmbushVisibilityMixin {

    @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
    private double lamplight$ambushVisibility(double original, @Nullable Entity targetingEntity) {
        return ArsenalHandler.ambushVisibility((LivingEntity) (Object) this, original);
    }
}
