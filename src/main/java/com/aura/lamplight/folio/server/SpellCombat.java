package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SideDamage;
import com.aura.lamplight.folio.entity.BloodThrallEntity;
import com.aura.lamplight.folio.spell.SpellSchool;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpellCombat {
    private SpellCombat() {}


    public static boolean canHarm(final @Nullable LivingEntity caster, final Entity target) {
        if (!(target instanceof LivingEntity living)
            || !living.isAlive()
            || living.isSpectator()
            || living instanceof ArmorStand
            || living == caster) {
            return false;
        }
        return caster == null || !isFriendly(caster, living);
    }

    public static boolean isFriendly(final LivingEntity caster, final LivingEntity other) {
        if (other == caster || caster.isAlliedTo(other)) {
            return true;
        }
        if (other instanceof OwnableEntity pet && pet.getOwnerReference() != null
            && pet.getOwnerReference().getUUID().equals(caster.getUUID())) {
            return true;
        }
        if (other instanceof BloodThrallEntity thrall && thrall.isOwnedBy(caster)) {
            return true;
        }
        return other instanceof Player victim && caster instanceof Player player && !player.canHarmPlayer(victim);
    }

    public static boolean canHelp(final LivingEntity caster, final Entity target) {
        return target instanceof LivingEntity living
            && living.isAlive()
            && !living.isSpectator()
            && !(living instanceof ArmorStand)
            && isFriendly(caster, living);
    }


    public static boolean damage(
        final ServerLevel level,
        final @Nullable LivingEntity caster,
        final LivingEntity target,
        final SpellSchool school,
        final float amount,
        final int stacks
    ) {
        if (!SideDamage.deal(level, target, FolioDamageTypes.of(school), caster, amount)) {
            return false;
        }
        if (stacks > 0 && target.isAlive()) {
            SchoolEffects.onSpellDamage(school, caster, target, stacks);
        }
        return true;
    }

    public static boolean damageAs(
        final ServerLevel level,
        final @Nullable LivingEntity caster,
        final LivingEntity target,
        final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> type,
        final float amount
    ) {
        return SideDamage.deal(level, target, type, caster, amount);
    }


    public static List<LivingEntity> harmableNear(
        final ServerLevel level,
        final @Nullable LivingEntity caster,
        final Vec3 center,
        final double radius
    ) {
        return near(level, center, radius, e -> canHarm(caster, e));
    }

    public static List<LivingEntity> friendliesNear(
        final ServerLevel level,
        final LivingEntity caster,
        final Vec3 center,
        final double radius
    ) {
        return near(level, center, radius, e -> canHelp(caster, e));
    }

    public static List<LivingEntity> near(
        final ServerLevel level,
        final Vec3 center,
        final double radius,
        final Predicate<LivingEntity> filter
    ) {
        AABB box = new AABB(center, center).inflate(radius);
        double radiusSqr = radius * radius;
        List<LivingEntity> found = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, box, living ->
            living.isAlive() && filter.test(living)
                && closestPointDistanceSqr(living, center) <= radiusSqr));
        found.sort(Comparator.comparingDouble(e -> e.position().distanceToSqr(center)));
        return found;
    }

    private static double closestPointDistanceSqr(final Entity entity, final Vec3 point) {
        AABB box = entity.getBoundingBox();
        double x = Mth.clamp(point.x, box.minX, box.maxX) - point.x;
        double y = Mth.clamp(point.y, box.minY, box.maxY) - point.y;
        double z = Mth.clamp(point.z, box.minZ, box.maxZ) - point.z;
        return x * x + y * y + z * z;
    }

    public static @Nullable LivingEntity aimedEntity(
        final ServerLevel level,
        final LivingEntity caster,
        final double range,
        final Predicate<LivingEntity> filter
    ) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getViewVector(1.0F).scale(range));
        BlockHitResult block = level.clip(new ClipContext(
            eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();

        AABB sweep = caster.getBoundingBox().expandTowards(limit.subtract(eye)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster, eye, limit, sweep,
            e -> e instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && filter.test(living),
            range * range);
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    public static Vec3 aimPoint(final ServerLevel level, final LivingEntity caster, final double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getViewVector(1.0F).scale(range));
        BlockHitResult block = level.clip(new ClipContext(
            eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return block.getType() == HitResult.Type.MISS ? end : block.getLocation();
    }

    public static @Nullable BlockHitResult aimBlock(final ServerLevel level, final LivingEntity caster, final double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getViewVector(1.0F).scale(range));
        BlockHitResult block = level.clip(new ClipContext(
            eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return block.getType() == HitResult.Type.MISS ? null : block;
    }

    public static boolean hasLineOfSight(final ServerLevel level, final Vec3 from, final Entity target) {
        Vec3 to = target.getBoundingBox().getCenter();
        BlockHitResult hit = level.clip(new ClipContext(
            from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        return hit.getType() == HitResult.Type.MISS
            || hit.getLocation().distanceToSqr(from) >= to.distanceToSqr(from) - 0.25D;
    }

    public static void shove(final LivingEntity target, final Vec3 origin, final double strength, final double lift) {
        Vec3 away = target.position().subtract(origin);
        Vec3 flat = new Vec3(away.x, 0.0D, away.z);
        flat = flat.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        double resistance = 1.0D - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        Vec3 push = flat.scale(strength * Math.max(0.0D, resistance)).add(0.0D, lift * Math.max(0.0D, resistance), 0.0D);
        target.setDeltaMovement(target.getDeltaMovement().add(push));
        target.hurtMarked = true;
    }
}
