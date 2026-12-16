package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.BloodhoundClient;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelExtractor.class)
public abstract class BloodhoundCullMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void lamplight$keepQuarry(final Entity entity, final Frustum frustum, final double camX, final double camY,
                                      final double camZ, final CallbackInfoReturnable<Boolean> cir) {
        if (BloodhoundClient.isQuarry(entity)) {
            cir.setReturnValue(true);
        }
    }
}
