package com.aura.lamplight.mixin.challenge;

import com.aura.lamplight.challenge.ChallengeTracker;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.advancements.triggers.PlayerTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Raid.class)
public class ChallengeRaidMixin {

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/advancements/triggers/PlayerTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void lamplight$raidWon(PlayerTrigger trigger, ServerPlayer player, Operation<Void> original) {
        original.call(trigger, player);
        ChallengeTracker.onRaidWon(player, (Raid) (Object) this);
    }
}
