package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class TotemAnimationMixin {
    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
    private void puppeteer$animateTotem(final DamageSource killingDamage, final CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && cir.getReturnValue()) {
            PlayerAnimationTracker.playOnce(player, Puppeteer.id("totem_pop"));
        }
    }
}
