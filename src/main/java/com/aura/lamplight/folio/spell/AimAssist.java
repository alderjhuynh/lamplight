package com.aura.lamplight.folio.spell;

public final class AimAssist {
    private AimAssist() {}

    public static final double BASE_MARGIN = 0.15D;
    public static final double MARGIN_PER_BLOCK = 0.012D;
    public static final double MAX_MARGIN = 0.6D;

    public static double margin(final double distance) {
        double d = Math.max(0.0D, distance);
        return Math.min(MAX_MARGIN, BASE_MARGIN + d * MARGIN_PER_BLOCK);
    }

    public static double distanceToRay(
        final double ox, final double oy, final double oz,
        final double dx, final double dy, final double dz,
        final double length,
        final double px, final double py, final double pz
    ) {
        double vx = px - ox;
        double vy = py - oy;
        double vz = pz - oz;
        double along = Math.max(0.0D, Math.min(length, vx * dx + vy * dy + vz * dz));
        double cx = ox + dx * along;
        double cy = oy + dy * along;
        double cz = oz + dz * along;
        double ex = px - cx;
        double ey = py - cy;
        double ez = pz - cz;
        return Math.sqrt(ex * ex + ey * ey + ez * ez);
    }
}
