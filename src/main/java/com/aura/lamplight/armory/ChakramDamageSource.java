package com.aura.lamplight.armory;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public class ChakramDamageSource extends DamageSource {
    public ChakramDamageSource(Holder<DamageType> type, Entity chakram, @Nullable Entity owner) {
        super(type, chakram, owner);
    }

    @Override
    public boolean isDirect() {
        return true;
    }
}
