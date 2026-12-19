package com.aura.lamplight.mixin.patchwork.sit;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerSittingPoseMixin {
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void lamplight$keepSittingPose(final CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.getPose() == Pose.SITTING) {
            ci.cancel();
        }
    }
}
