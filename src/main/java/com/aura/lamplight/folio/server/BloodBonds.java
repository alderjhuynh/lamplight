package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.effect.FolioDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

public final class BloodBonds {
    private BloodBonds() {}

    private static final float MINIMUM = 0.01F;
    public static boolean canCarry(final DamageSource source) {
        return !source.is(FolioDamageTypes.TETHER)
            && !source.is(FolioDamageTypes.VOODOO)
            && !Corruption.isSelfDamage(source)
            && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public static void transfer(
        final ServerLevel level,
        final LivingEntity caster,
        final LivingEntity victim,
        final ResourceKey<DamageType> type,
        final float amount
    ) {
        if (amount < MINIMUM) {
            return;
        }
        SpellKit.later(0, () -> {
            if (victim.isRemoved() || victim.level() != level || BloodveilState.isVeiled(victim)
                || !SpellCombat.canHarm(caster, victim)) {
                return;
            }
            SpellCombat.damageAs(level, caster, victim, type, amount);
        });
    }
}
