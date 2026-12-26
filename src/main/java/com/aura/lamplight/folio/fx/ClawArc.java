package com.aura.lamplight.folio.fx;

import net.minecraft.world.phys.Vec3;

public final class ClawArc {
    private ClawArc() {}

    public static final int CLAWS = 3;
    public static final int FINISHER = 2;

    private static final double SPREAD = Math.toRadians(72.0D);

    public static Vec3 point(final Vec3 origin, final float yaw, final float pitch, final boolean finisher,
                             final int side, final int claw, final double t) {
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 right = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        Vec3 up = right.cross(forward).normalize();

        double angle = SPREAD * (1.0D - 2.0D * t) * side;
        double radius = (finisher ? 2.2D : 1.85D) + (claw - 1) * 0.08D;
        double lateral = Math.sin(angle) * radius;
        double slope = finisher ? 0.85D : 0.42D;
        double vertical = lateral * slope * side + (claw - 1) * 0.27D;
        double depth = Math.cos(angle) * radius * 0.8D + 0.45D;

        return origin.add(right.scale(lateral)).add(up.scale(vertical)).add(forward.scale(depth));
    }
}
