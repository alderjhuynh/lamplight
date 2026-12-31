package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.CrimsonStepClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class CrimsonStepCameraMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void lamplight$turnToTarget(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        CrimsonStepClient.turnCamera();
    }
}
