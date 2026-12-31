package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.server.SpellCombat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpellTargeting {
    private SpellTargeting() {}

    private static final double LOCK_SLACK = 2.5D;
    private static final Map<UUID, Integer> LOCKS = new HashMap<>();

    public static @Nullable LivingEntity resolve(final Level level, final LivingEntity caster, final TargetProfile profile) {
        Predicate<LivingEntity> filter = filterFor(caster, profile);
        LivingEntity locked = locked(level, caster, profile, filter);
        if (locked != null) {
            return locked;
        }
        LivingEntity aimed = aim(level, caster, profile.range(), filter);
        if (aimed == null && profile.hasCone()) {
            aimed = cone(level, caster, profile, filter);
        }
        return aimed;
    }

    public static void storeLock(final UUID caster, final int entityId) {
        if (entityId < 0) {
            LOCKS.remove(caster);
        } else {
            LOCKS.put(caster, entityId);
        }
    }

    /**
     * What the caster's own screen shows as locked. The server sees moving targets ahead of the
     * client, so it takes the client's pick as long as that pick is still plausible.
     */
    private static @Nullable LivingEntity locked(
        final Level level,
        final LivingEntity caster,
        final TargetProfile profile,
        final Predicate<LivingEntity> filter
    ) {
        if (level.isClientSide()) {
            return null;
        }
        Integer id = LOCKS.get(caster.getUUID());
        if (id == null || !(level.getEntity(id) instanceof LivingEntity target)
            || target == caster || !target.isAlive() || target.isSpectator() || !filter.test(target)) {
            return null;
        }
        AimRay ray = SpellAim.ray(caster, 1.0F);
        Vec3 origin = ray.origin();
        Vec3 toward = target.getBoundingBox().getCenter().subtract(origin);
        double reach = Math.max(profile.range(), profile.hasCone() ? profile.coneReach() : 0.0D) + LOCK_SLACK;
        if (toward.length() > reach + target.getBbWidth()) {
            return null;
        }
        boolean nearRay = target.getBoundingBox().inflate(LOCK_SLACK)
            .clip(origin, origin.add(ray.direction().scale(reach))).isPresent()
            || target.getBoundingBox().inflate(LOCK_SLACK).contains(origin);
        boolean inCone = profile.hasCone() && toward.normalize().dot(ray.direction()) >= profile.coneDot() - 0.05D;
        if (!nearRay && !inCone) {
            return null;
        }
        boolean visible = SpellCombat.hasLineOfSight(level, origin, target)
            || caster.hasLineOfSight(target);
        return visible ? target : null;
    }

    public static Predicate<LivingEntity> filterFor(final LivingEntity caster, final TargetProfile profile) {
        Predicate<LivingEntity> allowed = profile.mode() == TargetProfile.Mode.HARM
            ? e -> SpellCombat.canHarm(caster, e) && !com.aura.lamplight.folio.server.BloodveilState.isVeiled(e)
            : e -> SpellCombat.canHelp(caster, e);
        // The lock is never drawn on something the caster cannot see, so spells don't pick it either.
        return caster instanceof Player player ? allowed.and(e -> !e.isInvisibleTo(player)) : allowed;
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
