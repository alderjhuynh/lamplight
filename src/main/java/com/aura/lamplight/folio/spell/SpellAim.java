package com.aura.lamplight.folio.spell;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpellAim {
    private SpellAim() {}

    private static final double MAX_ORIGIN_OFFSET = 8.0D;
    public static final double FACING_RANGE = 48.0D;

    private static final Map<UUID, AimRay> SERVER = new HashMap<>();
    private static ClientResolver clientResolver = caster -> null;

    @FunctionalInterface
    public interface ClientResolver {
        @Nullable AimRay resolve(Entity caster);
    }

    public static void installClientResolver(final ClientResolver resolver) {
        clientResolver = resolver;
    }

    public static void store(final UUID caster, final Optional<AimRay> aim) {
        if (aim.isPresent()) {
            SERVER.put(caster, aim.get());
        } else {
            SERVER.remove(caster);
        }
    }

    public static void clear(final UUID caster) {
        SERVER.remove(caster);
    }

    public static @Nullable AimRay crosshair(final Entity caster, final float partialTick) {
        AimRay aim = caster.level().isClientSide() ? clientResolver.resolve(caster) : SERVER.get(caster.getUUID());
        if (aim == null || !isFinite(aim.origin()) || !isFinite(aim.direction())
            || aim.direction().lengthSqr() < 0.5D) {
            return null;
        }
        Vec3 eye = caster.getEyePosition(partialTick);
        if (eye.distanceToSqr(aim.origin()) > MAX_ORIGIN_OFFSET * MAX_ORIGIN_OFFSET) {
            return null;
        }
        BlockHitResult wall = caster.level().clip(new ClipContext(
            eye, aim.origin(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (wall.getType() == HitResult.Type.MISS) {
            return aim;
        }
        return new AimRay(eye.lerp(wall.getLocation(), 0.9D), aim.direction());
    }

    public static AimRay ray(final Entity caster, final float partialTick) {
        AimRay aim = crosshair(caster, partialTick);
        return aim != null
            ? aim
            : new AimRay(caster.getEyePosition(partialTick), caster.getViewVector(partialTick));
    }

    public static Vec3 point(final Entity caster, final double range) {
        AimRay aim = ray(caster, 1.0F);
        Vec3 end = aim.origin().add(aim.direction().scale(range));
        BlockHitResult block = caster.level().clip(new ClipContext(
            aim.origin(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return block.getType() == HitResult.Type.MISS ? end : block.getLocation();
    }

    public static Vec3 impactPoint(final Entity caster, final double range) {
        Vec3 origin = ray(caster, 1.0F).origin();
        Vec3 nearest = point(caster, range);
        AABB sweep = new AABB(origin, nearest).inflate(1.0D);
        for (Entity entity : caster.level().getEntities(caster, sweep,
                e -> e instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && e.isPickable())) {
            Vec3 hit = entity.getBoundingBox().inflate(entity.getPickRadius()).clip(origin, nearest).orElse(null);
            if (hit != null) {
                nearest = hit;
            }
        }
        return nearest;
    }

    public static Vec3 direction(final Entity caster, final float partialTick) {
        AimRay aim = crosshair(caster, partialTick);
        if (aim == null) {
            return caster.getViewVector(partialTick);
        }
        Vec3 toward = impactPoint(caster, FACING_RANGE).subtract(caster.getEyePosition(partialTick));
        return toward.lengthSqr() < 1.0D || toward.dot(aim.direction()) <= 0.0D ? aim.direction() : toward.normalize();
    }

    private static boolean isFinite(final Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }
}
