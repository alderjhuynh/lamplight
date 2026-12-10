package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.holy.HolyHealing;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class HealMixin {

    @Inject(method = "heal", at = @At("HEAD"))
    private void folio$onHeal(final float heal, final CallbackInfo ci) {
        HolyHealing.onHealed((LivingEntity) (Object) this, heal);
    }
}
