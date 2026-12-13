package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class StalkerNameTagMixin {

    @Inject(method = "shouldShowName", at = @At("HEAD"), cancellable = true)
    private void lamplight$stalkerHideName(LivingEntity entity, double distanceToCameraSq,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (StalkerNames.wearsStalker(entity)) {
            cir.setReturnValue(false);
        }
    }
}
