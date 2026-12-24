package com.aura.lamplight.mixin.challenge;

import com.aura.lamplight.challenge.ChallengeTracker;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class ChallengeDamageMixin {

    @Unique
    private boolean lamplight$died;

    @Inject(method = "die", at = @At("HEAD"))
    private void lamplight$markDied(DamageSource source, CallbackInfo ci) {
        this.lamplight$died = true;
    }

    @WrapMethod(method = "hurtServer")
    private boolean lamplight$trackChallenges(ServerLevel level, DamageSource source, float damage,
                                              Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        float before = self.getHealth() + self.getAbsorptionAmount();
        boolean diedBefore = this.lamplight$died;
        boolean hurt = original.call(level, source, damage);
        if (hurt) {
            boolean killed = !diedBefore && this.lamplight$died;
            float after = killed ? 0.0F : self.getHealth() + self.getAbsorptionAmount();
            ChallengeTracker.afterDamage(level, self, source, before - after, killed);
        }
        return hurt;
    }
}
