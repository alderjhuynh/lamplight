package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArsenalHandler;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class ArsenalPlayerMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void arsenal$attack(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (ArsenalHandler.attackLocked(self)) {
            ci.cancel();
            return;
        }
        ArsenalHandler.noteAttack(self, target);
        if (!self.level().isClientSide()) {
            RebuildHandler.noteAttackAttempt(self);
            RebuildHandler.beginAttack(self, target);
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void arsenal$attackEnd(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) {
            RebuildHandler.endAttack(self);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void arsenal$tick(CallbackInfo ci) {
        ArsenalHandler.tickClient((Player) (Object) this);
    }
}
