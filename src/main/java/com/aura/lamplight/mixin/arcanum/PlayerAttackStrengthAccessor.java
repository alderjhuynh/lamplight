package com.aura.lamplight.mixin.arcanum;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface PlayerAttackStrengthAccessor {
    @Accessor("attackStrengthTicker")
    int arsenal$getAttackStrengthTicker();

    @Accessor("attackStrengthTicker")
    void arsenal$setAttackStrengthTicker(int ticks);
}
