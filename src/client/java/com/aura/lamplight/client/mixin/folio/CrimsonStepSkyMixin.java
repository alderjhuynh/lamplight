package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.CrimsonStepClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SkyRenderer.class, priority = 1500)
public class CrimsonStepSkyMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void lamplight$blackSky(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state,
                                    CallbackInfo ci) {
        float dark = CrimsonStepClient.darkness();
        if (dark <= 0.0F) {
            return;
        }
        state.skyColor = ARGB.srgbLerp(dark, state.skyColor, 0xFF000000);
        state.sunriseAndSunsetColor = ARGB.color(
            Math.round(ARGB.alpha(state.sunriseAndSunsetColor) * (1.0F - dark)), state.sunriseAndSunsetColor);
        state.starBrightness *= 1.0F - dark;
        state.rainBrightness *= 1.0F - dark;
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
    private void lamplight$noBodies(PoseStack poseStack, float sunAngle, float moonAngle, float starAngle,
                                    MoonPhase moonPhase, float rainBrightness, float starBrightness, CallbackInfo ci) {
        if (CrimsonStepClient.darkness() > 0.5F) {
            ci.cancel();
        }
    }

    @Inject(method = "renderEndSky", at = @At("HEAD"), cancellable = true)
    private void lamplight$noEndSky(CallbackInfo ci) {
        if (CrimsonStepClient.darkness() > 0.5F) {
            ci.cancel();
        }
    }

    @Inject(method = "renderEndFlash", at = @At("HEAD"), cancellable = true)
    private void lamplight$noEndFlash(PoseStack poseStack, float intensity, float xAngle, float yAngle,
                                      CallbackInfo ci) {
        if (CrimsonStepClient.darkness() > 0.5F) {
            ci.cancel();
        }
    }
}
