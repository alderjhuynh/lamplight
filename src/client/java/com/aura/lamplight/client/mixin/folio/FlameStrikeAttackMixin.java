package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.FlameStrikeSwingPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class FlameStrikeAttackMixin {

    @Inject(
        method = "startAttack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V",
            ordinal = 0
        )
    )
    private void lamplight$reportPiercingAttack(final CallbackInfoReturnable<Boolean> cir) {
        lamplight$sendAttack();
    }

    @Inject(
        method = "startAttack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V",
            ordinal = 1
        )
    )
    private void lamplight$reportAttack(final CallbackInfoReturnable<Boolean> cir) {
        lamplight$sendAttack();
    }

    private static void lamplight$sendAttack() {
        ClientPlayNetworking.send(FlameStrikeSwingPayload.INSTANCE);
    }
}
