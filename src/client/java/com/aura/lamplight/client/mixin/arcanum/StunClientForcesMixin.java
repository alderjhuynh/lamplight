package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.StunClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class StunClientForcesMixin {

    @ModifyVariable(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private Vec3 lamplight$stunZeroMotion(final Vec3 motion) {
        return lamplight$localStunned() ? Vec3.ZERO : motion;
    }

    @Inject(method = "push(DDD)V", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunNoPush(final double xa, final double ya, final double za, final CallbackInfo ci) {
        if (lamplight$localStunned()) {
            ci.cancel();
        }
    }

    private boolean lamplight$localStunned() {
        return StunClient.active() && (Object) this == Minecraft.getInstance().player;
    }
}
