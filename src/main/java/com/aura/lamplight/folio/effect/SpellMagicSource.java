package com.aura.lamplight.folio.effect;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public final class SpellMagicSource extends DamageSource {
    public SpellMagicSource(final ServerLevel level, final Entity direct, final @Nullable Entity caster) {
        super(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.INDIRECT_MAGIC), direct, caster);
    }

    @Override
    public boolean is(final TagKey<DamageType> tag) {
        return !DamageTypeTags.BYPASSES_ARMOR.equals(tag) && super.is(tag);
    }
}
