package com.aura.lamplight.folio.spell;

public final class GaleWheelGeometry {
    private GaleWheelGeometry() {}

    public static final double REACH = 1.8D;
    public static final double DROP = 0.3D;
    public static final double HALF_DEPTH = 0.75D;
    public static final double WALL_GAP = 0.3D;
    public static final float DEGREES_PER_TICK = 60.0F;
    public static final int SPIN_UP_TICKS = 6;

    public static double radius(final int level) {
        return Spell.tierD(level, 1.1D, 1.15D, 1.2D, 1.3D, 1.4D);
    }

    public static boolean inWheel(
        final double x, final double y, final double z,
        final double axisX, final double axisY, final double axisZ,
        final double radius
    ) {
        double along = x * axisX + y * axisY + z * axisZ;
        if (Math.abs(along) > HALF_DEPTH) {
            return false;
        }
        double acrossSqr = x * x + y * y + z * z - along * along;
        return acrossSqr <= radius * radius;
    }
}
