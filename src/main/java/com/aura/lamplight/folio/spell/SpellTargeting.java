package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.server.SpellCombat;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpellTargeting {
    private SpellTargeting() {}

    public static @Nullable LivingEntity resolve(final Level level, final LivingEntity caster, final TargetProfile profile) {
        Predicate<LivingEntity> filter = filterFor(caster, profile);
        LivingEntity aimed = aim(level, caster, profile.range(), filter);
        if (aimed == null && profile.hasCone()) {
            aimed = cone(level, caster, profile, filter);
        }
        return aimed;
    }

    public static Predicate<LivingEntity> filterFor(final LivingEntity caster, final TargetProfile profile) {
        return profile.mode() == TargetProfile.Mode.HARM
            ? e -> SpellCombat.canHarm(caster, e) && !com.aura.lamplight.folio.server.BloodveilState.isVeiled(e)
            : e -> SpellCombat.canHelp(caster, e);
    }

    public static @Nullable LivingEntity aim(
        final Level level,
        final LivingEntity caster,
        final double range,
        final Predicate<LivingEntity> filter
    ) {
        AimRay ray = SpellAim.ray(caster, 1.0F);
        Vec3 origin = ray.origin();
        Vec3 view = ray.direction();
        Vec3 end = origin.add(view.scale(range));
        BlockHitResult block = level.clip(new ClipContext(
            origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        double length = origin.distanceTo(limit);

        AABB sweep = caster.getBoundingBox().minmax(new AABB(origin, limit)).inflate(1.0D + AimAssist.MAX_MARGIN);
        List<Entity> candidates = level.getEntities(caster, sweep, e ->
            e instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && filter.test(living));

        LivingEntity exact = null;
        double exactDistance = Double.MAX_VALUE;
        for (Entity entity : candidates) {
            AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
            var hit = box.clip(origin, limit);
            if (hit.isPresent()) {
                double d = origin.distanceToSqr(hit.get());
                if (d < exactDistance) {
                    exactDistance = d;
                    exact = (LivingEntity) entity;
                }
            }
        }
        if (exact != null) {
            return exact;
        }

        LivingEntity assisted = null;
        double bestMiss = Double.MAX_VALUE;
        for (Entity entity : candidates) {
            AABB box = entity.getBoundingBox();
            Vec3 center = box.getCenter();
            double margin = AimAssist.margin(origin.distanceTo(center));
            if (box.inflate(entity.getPickRadius() + margin).clip(origin, limit).isEmpty()) {
                continue;
            }
            double miss = AimAssist.distanceToRay(origin.x, origin.y, origin.z, view.x, view.y, view.z, length,
                center.x, center.y, center.z);
            if (miss < bestMiss) {
                bestMiss = miss;
                assisted = (LivingEntity) entity;
            }
        }
        return assisted;
    }

    public static @Nullable LivingEntity cone(
        final Level level,
        final LivingEntity caster,
        final TargetProfile profile,
        final Predicate<LivingEntity> filter
    ) {
        AimRay ray = SpellAim.ray(caster, 1.0F);
        Vec3 eye = ray.origin();
        Vec3 view = ray.direction();
        List<LivingEntity> near = SpellCombat.near(level, eye, profile.coneReach(), filter);
        for (LivingEntity candidate : near) {
            if (candidate == caster) {
                continue;
            }
            Vec3 toward = candidate.getBoundingBox().getCenter().subtract(eye);
            if (toward.lengthSqr() < 1.0E-6D) {
                continue;
            }
            if (toward.normalize().dot(view) >= profile.coneDot() && SpellCombat.hasLineOfSight(level, eye, candidate)) {
                return candidate;
            }
        }
        return null;
    }
}
