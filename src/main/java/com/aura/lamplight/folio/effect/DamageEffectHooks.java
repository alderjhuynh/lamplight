package com.aura.lamplight.folio.effect;

import com.aura.lamplight.folio.server.Corruption;
import com.aura.lamplight.folio.warlock.Passives;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class DamageEffectHooks {
    private DamageEffectHooks() {}

    @FunctionalInterface
    public interface Modifier {
        float modify(ServerLevel level, LivingEntity target, DamageSource source, float damage);
    }

    @FunctionalInterface
    public interface Interceptor {
        boolean cancel(ServerLevel level, LivingEntity target, DamageSource source, float damage);
    }

    @FunctionalInterface
    public interface HealthLossListener {
        void onHealthLost(ServerLevel level, LivingEntity target, DamageSource source, float lost);
    }

    private static final List<HealthLossListener> LOSS_LISTENERS = new ArrayList<>();
    private static final List<Modifier> MODIFIERS = new ArrayList<>();
    private static final List<Interceptor> INTERCEPTORS = new ArrayList<>();

    public static void registerModifier(final Modifier modifier) {
        MODIFIERS.add(modifier);
    }

    public static void registerInterceptor(final Interceptor interceptor) {
        INTERCEPTORS.add(interceptor);
    }

    public static void registerHealthLoss(final HealthLossListener listener) {
        LOSS_LISTENERS.add(listener);
    }

    public static void healthLost(
        final ServerLevel level,
        final LivingEntity target,
        final DamageSource source,
        final float lost
    ) {
        for (HealthLossListener listener : LOSS_LISTENERS) {
            listener.onHealthLost(level, target, source, lost);
        }
    }

    public static boolean intercept(
        final ServerLevel level,
        final LivingEntity target,
        final DamageSource source,
        final float damage
    ) {
        if (INTERCEPTORS.isEmpty() || damage <= 0.0F || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || Corruption.isSelfDamage(source)) {
            return false;
        }
        for (Interceptor interceptor : INTERCEPTORS) {
            if (interceptor.cancel(level, target, source, damage)) {
                return true;
            }
        }
        return false;
    }

    public static float modifyIncomingDamage(
        final ServerLevel level,
        final LivingEntity target,
        final DamageSource source,
        final float incoming
    ) {
        if (incoming <= 0.0F
            || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            || Corruption.isSelfDamage(source)
            || target.isInvulnerableTo(level, source)) {
            return incoming;
        }

        if (source.getDirectEntity() instanceof DamageRecorder recorder) {
            recorder.recordDamaged(target);
        }

        float damage = incoming;
        if (source.is(DamageTypeTags.IS_FIRE) && isLamplightFire(source)
            && target.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            damage *= EffectTuning.FIRE_RESISTANCE_DAMAGE_SCALE;
        }
        boolean melee = isMelee(source);

        if (source.getEntity() instanceof LivingEntity attacker && (melee || source.is(FolioEffectTags.RANGED))) {
            int judgement = SchoolEffects.stacks(attacker, SchoolStatus.JUDGEMENT);
            damage *= reduction(judgement, judgement == 0 ? 0.0F : Passives.judgementPerStack(
                EffectTuning.JUDGEMENT_REDUCTION_PER_STACK,
                SchoolEffects.applier(level, attacker, SchoolStatus.JUDGEMENT)));
        }

        if (melee && damage > 0.0F) {
            int voidStacks = SchoolEffects.stacks(target, SchoolStatus.VOID);
            if (voidStacks > 0) {
                damage *= 1.0F + voidStacks * EffectTuning.VOID_BONUS_PER_STACK;
                target.removeEffect(FolioEffects.VOID);
                Passives.voidStruck(source.getEntity());
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY(0.5D), target.getZ(),
                    6 + voidStacks * 3, 0.25D, 0.35D, 0.25D, 0.08D);
            }
        }

        if (damage > 0.0F) {
            int resilience = SchoolEffects.stacks(target, SchoolStatus.RESILIENCE);
            if (resilience > 0) {
                damage *= reduction(resilience, EffectTuning.RESILIENCE_REDUCTION_PER_STACK);
                target.removeEffect(FolioEffects.RESILIENCE);
                Passives.resilienceSpent(target);
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.9F, 0.7F);
                level.sendParticles(ParticleTypes.COMPOSTER, target.getX(), target.getY(0.5D), target.getZ(),
                    4 + resilience * 2, 0.4D, 0.5D, 0.4D, 0.02D);
            }
        }

        for (Modifier modifier : MODIFIERS) {
            if (damage <= 0.0F) {
                break;
            }
            damage = modifier.modify(level, target, source, damage);
        }

        if (damage > 0.0F) {
            ShockChain.onDamaged(level, target, source, damage);
        }
        return damage;
    }

    public static boolean isLamplightFire(final DamageSource source) {
        return source.is(FolioDamageTypes.FLAME)
            || source.is(FolioDamageTypes.BURN)
            || source.is(FolioDamageTypes.BURN_EXPLOSION);
    }

    public static boolean isMelee(final DamageSource source) {
        return source.getEntity() != null
            && source.getDirectEntity() == source.getEntity()
            && source.is(FolioEffectTags.MELEE);
    }

    private static float reduction(final int stacks, final float perStack) {
        return Math.max(0.0F, 1.0F - stacks * perStack);
    }
}
