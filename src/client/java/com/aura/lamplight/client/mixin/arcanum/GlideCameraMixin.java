package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ability.GlideCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class GlideCameraMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void lamplight$cacheGlideRoll(DeltaTracker deltaTracker, CallbackInfo ci) {
        GlideCamera.prepareFrame(deltaTracker.getGameTimeDeltaPartialTick(true));
    }

    @ModifyArg(
            method = "setRotation",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;",
                    remap = false
            ),
            index = 2
    )
    private float lamplight$addGlideRoll(float original) {
        return original + GlideCamera.cameraRollRadians();
    }
}
