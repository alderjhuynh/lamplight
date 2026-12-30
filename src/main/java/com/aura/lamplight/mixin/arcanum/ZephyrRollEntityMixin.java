package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ZephyrState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class ZephyrRollEntityMixin {

    @Inject(method = "canBeHitByProjectile", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollThroughProjectiles(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && ZephyrState.isActive(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollThroughExplosions(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && ZephyrState.isActive(player)) {
            cir.setReturnValue(true);
        }
    }
}
