package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.CombatFlourishHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class RallyBlockMixin {

    @Inject(method = "applyItemBlocking", at = @At("RETURN"))
    private void lamplight$rally(ServerLevel level, DamageSource source, float damage,
                                 CallbackInfoReturnable<Float> cir) {
        CombatFlourishHandler.onBlock((LivingEntity) (Object) this, source, cir.getReturnValue());
    }
}
