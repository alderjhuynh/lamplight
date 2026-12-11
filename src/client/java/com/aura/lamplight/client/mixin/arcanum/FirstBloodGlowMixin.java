package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.FirstBloodClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class FirstBloodGlowMixin {

    @Inject(method = "isCurrentlyGlowing", at = @At("RETURN"), cancellable = true)
    private void lamplight$firstBloodGlow(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && FirstBloodClient.shouldGlow((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
