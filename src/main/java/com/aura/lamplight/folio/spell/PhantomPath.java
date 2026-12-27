package com.aura.lamplight.folio.spell;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PhantomPath {
    private PhantomPath() {}

    private static final double CHEST = 1.1D;

    public static Vec3 destination(final Level level, final Entity mover, final Vec3 from, final Entity target) {
        Vec3 at = target.position();
        double dx = at.x - from.x;
        double dz = at.z - from.z;
        double flat = Math.hypot(dx, dz);
        double standoff = Math.max(1.5D, target.getBbWidth() * 0.5D + 1.0D);
        Vec3 to = flat <= standoff
            ? new Vec3(from.x, at.y, from.z)
            : at.subtract(dx / flat * standoff, 0.0D, dz / flat * standoff);

        Vec3 start = from.add(0.0D, CHEST, 0.0D);
        Vec3 end = to.add(0.0D, CHEST, 0.0D);
        BlockHitResult block = level.clip(new ClipContext(start, end,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mover));
        if (block.getType() == HitResult.Type.MISS) {
            return to;
        }
        Vec3 back = start.subtract(block.getLocation());
        return block.getLocation().add(back.normalize().scale(Math.min(0.5D, back.length()))).subtract(0.0D, CHEST, 0.0D);
    }

    public static float yaw(final Vec3 from, final Vec3 toward, final float fallback) {
        double dx = toward.x - from.x;
        double dz = toward.z - from.z;
        return dx * dx + dz * dz < 1.0E-4D ? fallback : (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}
