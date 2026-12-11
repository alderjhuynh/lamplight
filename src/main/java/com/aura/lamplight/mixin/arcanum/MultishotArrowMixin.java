package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArsenalHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public class MultishotArrowMixin {

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void lamplight$multishotHits(EntityHitResult hitResult, CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        if (!self.level().isClientSide() && self.entityTags().contains(ArsenalHandler.TAG_MULTISHOT)
                && hitResult.getEntity() instanceof LivingEntity target) {
            target.invulnerableTime = 0;
        }
    }
}
