package com.aura.lamplight.folio.effect;

import com.aura.lamplight.mixin.folio.LivingEntityLastHurtAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

public final class SideDamage {
    private SideDamage() {}

    public static boolean deal(
        final ServerLevel level,
        final LivingEntity target,
        final ResourceKey<DamageType> type,
        final @Nullable LivingEntity attacker,
        final float amount
    ) {
        return deal(level, target, type, attacker, amount, false);
    }

    public static boolean dealNoKnockback(
        final ServerLevel level,
        final LivingEntity target,
        final ResourceKey<DamageType> type,
        final @Nullable LivingEntity attacker,
        final float amount
    ) {
        return deal(level, target, type, attacker, amount, true);
    }

    private static boolean deal(
        final ServerLevel level,
        final LivingEntity target,
        final ResourceKey<DamageType> type,
        final @Nullable LivingEntity attacker,
        final float amount,
        final boolean noKnockback
    ) {
        if (!target.isAlive() || amount <= 0.0F) {
            return false;
        }
        DamageSource source = new CreditedSource(
            level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type),
            attacker,
            noKnockback);

        LivingEntityLastHurtAccessor accessor = (LivingEntityLastHurtAccessor) target;
        int invulnerableTime = target.invulnerableTime;
        float lastHurt = accessor.folio$getLastHurt();
        target.invulnerableTime = 0;
        try {
            return target.hurtServer(level, source, amount);
        } finally {
            target.invulnerableTime = invulnerableTime;
            accessor.folio$setLastHurt(lastHurt);
        }
    }

    private static final class CreditedSource extends DamageSource {
        private final boolean noKnockback;

        private CreditedSource(final Holder<DamageType> type, final @Nullable LivingEntity attacker, final boolean noKnockback) {
            super(type, null, attacker);
            this.noKnockback = noKnockback;
        }

        @Override
        public boolean is(final TagKey<DamageType> tag) {
            return (this.noKnockback && DamageTypeTags.NO_KNOCKBACK.equals(tag)) || super.is(tag);
        }

        @Override
        public Component getLocalizedDeathMessage(final LivingEntity victim) {
            Entity attacker = this.getEntity();
            if (attacker == null || attacker == victim) {
                return Component.translatable("death.attack." + this.getMsgId(), victim.getDisplayName());
            }
            return Component.translatable("death.attack." + this.getMsgId() + ".player",
                victim.getDisplayName(), attacker.getDisplayName());
        }
    }
}
