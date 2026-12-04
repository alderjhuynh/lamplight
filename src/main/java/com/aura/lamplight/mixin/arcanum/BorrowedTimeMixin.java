package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.BorrowedTimeHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class BorrowedTimeMixin {

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void lamplight$borrowedTimeSave(DamageSource killingDamage, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && BorrowedTimeHandler.tryCheatDeath(player, killingDamage)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void lamplight$borrowedTimePardon(DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level() instanceof ServerLevel level) {
            BorrowedTimeHandler.onKill(level, self, source);
        }
    }
}
