package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArsenalHandler;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class ArsenalHurtMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void arsenal$cancelHurt(ServerLevel level, DamageSource source, float amount,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (RebuildHandler.isRecursing()) {
            return;
        }
        if (ArsenalHandler.shouldCancel(level, (LivingEntity) (Object) this, source)) {
            cir.setReturnValue(false);
        }
    }
}
