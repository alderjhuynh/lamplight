package com.aura.lamplight.arcanum.enchantment;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

public final class ChakramEnchantments {
    private ChakramEnchantments() {}

     static final int BUZZSAW_BASE_TICKS = 20;
    static final int BUZZSAW_TICKS_PER_LEVEL = 10;
    static final float BUZZSAW_RADIUS_BASE = 2.5F;
    static final float BUZZSAW_RADIUS_PER_LEVEL = 0.5F;
    public static final int BUZZSAW_PULSE_INTERVAL_TICKS = 5;
    static final float BUZZSAW_PULSE_DAMAGE_FRACTION = 0.25F;
    static final float BUZZSAW_MIN_PULSE_DAMAGE = 1.0F;
    static final float BUZZSAW_HEAL_RATIO = 0.35F;
    static final float BUZZSAW_HEAL_CAP_PER_PULSE = 1.0F;

    static final float SQUALL_RADIUS_BASE = 2.5F;
    static final float SQUALL_RADIUS_PER_LEVEL = 0.5F;
    private static final float[] SQUALL_KNOCKBACK = {1.2F, 1.75F, 2.2F};
    public static final int SQUALL_COOLDOWN_TICKS = 6;
    private static final double SQUALL_WALL_OFFSET = 0.35D;

    static final double TETHER_PULL_SPEED_BASE = 0.8D;
    static final double TETHER_PULL_SPEED_PER_LEVEL = 0.3D;
    static final double TETHER_MIN_DISTANCE = 2.0D;
    static final double TETHER_GROUND_LIFT = 0.3D;

    public record Levels(int buzzsaw, int accelerando, int squall, int tether) {
        public static final Levels NONE = new Levels(0, 0, 0, 0);

        public static Levels of(ItemStack stack) {
            if (stack == null || stack.isEmpty()) return NONE;
            return new Levels(
                    FreezeHandler.getLevel(stack, ArcanumEnchantments.BUZZSAW),
                    FreezeHandler.getLevel(stack, ArcanumEnchantments.ACCELERANDO),
                    FreezeHandler.getLevel(stack, ArcanumEnchantments.SQUALL),
                    FreezeHandler.getLevel(stack, ArcanumEnchantments.TETHER)
            );
        }
    }

    private static double scaled(double base, double perLevel, int level) {
        return base + Math.max(0, level - 1) * perLevel;
    }

    public static int buzzsawDurationTicks(int level) {
        return BUZZSAW_BASE_TICKS + Math.max(0, level - 1) * BUZZSAW_TICKS_PER_LEVEL;
    }

    public static float buzzsawRadius(int level) {
        return (float) scaled(BUZZSAW_RADIUS_BASE, BUZZSAW_RADIUS_PER_LEVEL, level);
    }

    public static float buzzsawPulseDamage(float chakramDamage) {
        return Math.max(BUZZSAW_MIN_PULSE_DAMAGE, chakramDamage * BUZZSAW_PULSE_DAMAGE_FRACTION);
    }

    public static float buzzsawPulse(ServerLevel level, Entity chakram, @Nullable LivingEntity owner, Vec3 center,
                                     float radius, float damage, DamageSource source, Predicate<LivingEntity> filter,
                                     java.util.function.Consumer<LivingEntity> onHit) {
        AABB area = new AABB(center, center).inflate(radius);
        double radiusSqr = (double) radius * radius;
        float dealt = 0.0F;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, filter)) {
            AABB box = target.getBoundingBox();
            if (box.distanceToSqr(center) > radiusSqr) continue;

            HitResult los = level.clip(new ClipContext(center, box.getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, chakram));
            if (los.getType() != HitResult.Type.MISS) continue;

            float before = target.getHealth();
            if (target.hurtServer(level, source, damage)) {
                dealt += Math.max(0.0F, before - target.getHealth());
                onHit.accept(target);
            }
        }

        if (dealt > 0.0F && owner != null && owner.isAlive()) {
            float heal = Math.min(BUZZSAW_HEAL_CAP_PER_PULSE, dealt * BUZZSAW_HEAL_RATIO);
            if (heal > 0.0F) {
                owner.heal(heal);
                level.sendParticles(ParticleTypes.HEART, owner.getX(), owner.getY() + owner.getBbHeight() * 0.8D,
                        owner.getZ(), 1, 0.3D, 0.2D, 0.3D, 0.0D);
            }
        }
        return dealt;
    }

    public static MobEffectInstance catchSpeed(int ticks, int accelerandoLevel) {
        int amplifier = Math.max(0, accelerandoLevel);
        return new MobEffectInstance(MobEffects.SPEED, ticks, amplifier, false, true);
    }

    public static float squallRadius(int level) {
        return (float) scaled(SQUALL_RADIUS_BASE, SQUALL_RADIUS_PER_LEVEL, level);
    }

    public static float squallKnockback(int level) {
        int index = Math.max(0, Math.min(level, SQUALL_KNOCKBACK.length) - 1);
        return SQUALL_KNOCKBACK[index];
    }

    private static ExplosionDamageCalculator squallCalculator(int level) {
         return new SimpleExplosionDamageCalculator(
                true, false, Optional.of(squallKnockback(level)),
                BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
        );
    }

    public static void squallBurst(ServerLevel level, Entity owner, Vec3 hitPoint, Vec3 normal, int squallLevel) {
        Vec3 at = hitPoint.add(normal.scale(SQUALL_WALL_OFFSET));
        level.explode(
                null,
                level.damageSources().explosion(null, owner),
                squallCalculator(squallLevel),
                at.x(), at.y(), at.z(),
                squallRadius(squallLevel),
                false,
                Level.ExplosionInteraction.TRIGGER,
                ParticleTypes.GUST_EMITTER_SMALL,
                ParticleTypes.GUST_EMITTER_LARGE,
                WeightedList.of(),
                SoundEvents.WIND_CHARGE_BURST
        );
    }

    public static double tetherPullSpeed(int level) {
        return scaled(TETHER_PULL_SPEED_BASE, TETHER_PULL_SPEED_PER_LEVEL, level);
    }

    public static void tetherPull(Entity owner, Vec3 target, int level) {
        if (level <= 0 || owner.isPassenger() || owner.isShiftKeyDown() || owner.isSpectator()) return;

        Vec3 toTarget = target.subtract(owner.getBoundingBox().getCenter());
        double distance = toTarget.length();
        if (distance <= TETHER_MIN_DISTANCE) return;

        Vec3 current = owner.getKnownMovement();
        Vec3 next = current.add(toTarget.scale(tetherPullSpeed(level) / distance));

        double cap = Math.max(tetherPullSpeed(level), current.length());
        double nextSpeed = next.length();
        if (nextSpeed > cap) {
            next = next.scale(cap / nextSpeed);
        }

        if (owner.onGround() && next.y < TETHER_GROUND_LIFT) {
            next = new Vec3(next.x, TETHER_GROUND_LIFT, next.z);
        }

        owner.setDeltaMovement(next);
        owner.hurtMarked = true;
    }
}
