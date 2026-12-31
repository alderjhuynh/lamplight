package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.CrimsonStepClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FogRenderer.class, priority = 1500)
public class CrimsonStepFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void lamplight$blackFog(Camera camera, int renderDistance, DeltaTracker deltaTracker,
                                    float darkenWorldAmount, ClientLevel level,
                                    CallbackInfoReturnable<FogData> cir) {
        float keep = 1.0F - CrimsonStepClient.darkness();
        FogData data = cir.getReturnValue();
        if (keep < 1.0F && data != null) {
            data.color.set(data.color.x * keep, data.color.y * keep, data.color.z * keep, data.color.w);
        }
    }
}
