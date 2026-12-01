package com.aura.lamplight.mixin.arcanum;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractArrow.class)
public interface ArrowBaseDamageAccessor {
    @Accessor("baseDamage")
    double arsenal$getBaseDamage();
}
