package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class HurtMarkBlendMixin {
    @Inject(method = "markHurt", at = @At("HEAD"), cancellable = true)
    private void lamplight$skipVelocityReplacement(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer sp
                && ServerPlayNetworking.canSend(sp, ArcanumPackets.KnockbackBlendPayload.TYPE)) {
            ci.cancel();
        }
    }
}
