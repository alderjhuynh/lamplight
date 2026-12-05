package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Knockback on a player with this mod's client: the server does NOT send a replacement velocity.
 * It works out the impulse vanilla just applied, puts the server-side velocity back, and tells the
 * client the impulse so the client blends it into its real velocity. Clients without the payload get
 * vanilla behaviour untouched.
 */
@Mixin(LivingEntity.class)
public abstract class KnockbackBlendMixin {
    @Unique
    private Vec3 lamplight$velocityBeforeKnockback;

    @Inject(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At("HEAD"))
    private void lamplight$captureVelocity(double power, double xd, double zd, DamageSource source, float damage,
                                           boolean comesFromEffect, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        this.lamplight$velocityBeforeKnockback = (self instanceof ServerPlayer sp && canBlend(sp))
                ? sp.getDeltaMovement() : null;
    }

    @Inject(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At("RETURN"))
    private void lamplight$sendImpulse(double power, double xd, double zd, DamageSource source, float damage,
                                       boolean comesFromEffect, CallbackInfo ci) {
        Vec3 before = this.lamplight$velocityBeforeKnockback;
        this.lamplight$velocityBeforeKnockback = null;
        LivingEntity self = (LivingEntity) (Object) this;
        if (before == null || !(self instanceof ServerPlayer sp)) return;

        Vec3 after = sp.getDeltaMovement();
        if (after.equals(before)) return;

        // Vanilla: after.xz = before.xz / 2 - push.xz  =>  recover push.
        double pushX = before.x / 2.0D - after.x;
        double pushZ = before.z / 2.0D - after.z;

        sp.setDeltaMovement(before);
        ServerPlayNetworking.send(sp, new ArcanumPackets.KnockbackBlendPayload(pushX, pushZ));
    }

    @Unique
    private static boolean canBlend(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, ArcanumPackets.KnockbackBlendPayload.TYPE);
    }
}
