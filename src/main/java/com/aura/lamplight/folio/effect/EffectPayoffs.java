package com.aura.lamplight.folio.effect;

import com.aura.lamplight.folio.entity.BloodThrallEntity;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.fx.HullFx;
import com.aura.lamplight.folio.warlock.Passives;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

final class EffectPayoffs {
    private EffectPayoffs() {}

    static void trigger(
        final ServerLevel level,
        final SchoolStatus status,
        final LivingEntity target,
        final @Nullable LivingEntity source
    ) {
        switch (status) {
            case CHILL -> freeze(level, target, source);
            case BURN -> explode(level, target, source);
            case BLEED -> rupture(level, target, source);
            case JUDGEMENT -> retribution(level, target, source);
            default -> throw new IllegalStateException(status + " has no payoff");
        }
    }

    private static void freeze(final ServerLevel level, final LivingEntity target, final @Nullable LivingEntity source) {
        target.addEffect(new MobEffectInstance(
            FolioEffects.FROZEN, Passives.freezeTicks(EffectTuning.FREEZE_TICKS, source), 0, false, true, true), source);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY(0.5D), target.getZ(),
            40, target.getBbWidth() * 0.5D, target.getBbHeight() * 0.4D, target.getBbWidth() * 0.5D, 0.08D);
    }

    private static void explode(final ServerLevel level, final LivingEntity target, final @Nullable LivingEntity source) {
        double x = target.getX();
        double y = target.getY(0.5D);
        double z = target.getZ();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, x, y, z, 50, 0.3D, 0.4D, 0.3D, 0.18D);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4F, 1.15F);
        SideDamage.deal(level, target, FolioDamageTypes.BURN_EXPLOSION, source, EffectTuning.EXPLODE_DAMAGE);
        Passives.burnExploded(level, target, source, EffectTuning.EXPLODE_DAMAGE);
    }

    private static void rupture(final ServerLevel level, final LivingEntity target, final @Nullable LivingEntity source) {
        double x = target.getX();
        double y = target.getY(0.5D);
        double z = target.getZ();
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x, y, z, 24, 0.35D, 0.45D, 0.35D, 0.2D);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, x, y, z, 60, 0.6D, 0.6D, 0.6D, 0.05D);
        level.playSound(null, x, y, z, SoundEvents.ZOMBIE_INFECT, SoundSource.PLAYERS, 1.0F, 0.6F);
        SideDamage.deal(level, target, FolioDamageTypes.RUPTURE, source, EffectTuning.RUPTURE_DAMAGE);
        if (source != null) {
            BloodThrallEntity.summon(level, source, target);
        }
    }

    private static void retribution(final ServerLevel level, final LivingEntity target, final @Nullable LivingEntity source) {
        RetributionHooks.fire(level, target, source);
        double x = target.getX();
        double y = target.getY();
        double z = target.getZ();
        Vec3 base = new Vec3(x, y, z);

        HullFx.pillar(level, base, 46.0F, 0.5F, 0xFFFFFF, 0xFFD23F, 34, 26.0F);

        Fx fx = Fx.on(level);
        Fx.Palette gold = Fx.Palette.HOLY;
        level.sendParticles(new com.aura.lamplight.folio.particle.BlastwaveParticleOptions(5.5F),
            x, y + 0.15D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        fx.flash(base.add(0.0D, 0.2D, 0.0D), gold.highlight(), 7.0F, 8);
        fx.shockwave(base.add(0.0D, 0.1D, 0.0D), gold.primary(), 7.0F);
        fx.ring(base.add(0.0D, 0.06D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), gold.highlight(), 4.0F, 14);
        fx.glyph(FxSprite.RING_RUNIC, base.add(0.0D, 0.05D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), gold.deep(), 2.6F, 34);
        fx.sparkCone(base.add(0.0D, 0.2D, 0.0D), new Vec3(0.0D, 1.0D, 0.0D), 0.5D, 28, 0.55D, gold.primary(), 0.14F, 18);
        fx.column(base, 9.0D, 0.6D, gold.primary(), 18);
        fx.burst(base.add(0.0D, 0.6D, 0.0D), gold.highlight(), 3.0F);

        level.playSound(null, x, y, z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2F, 1.3F);
        level.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.6F);
        SideDamage.deal(level, target, FolioDamageTypes.RETRIBUTION, source, EffectTuning.RETRIBUTION_DAMAGE);
    }
}
