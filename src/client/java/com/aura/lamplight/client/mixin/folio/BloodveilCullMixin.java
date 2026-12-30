package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.server.BloodveilState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class BloodveilCullMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void lamplight$veilCull(E entity, Frustum culler, double camX, double camY, double camZ,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (BloodveilState.isVeiled(entity) && entity != Minecraft.getInstance().player) {
            cir.setReturnValue(false);
        }
    }
}
