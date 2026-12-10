package com.aura.lamplight.folio.fx;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class HullFx {
    private HullFx() {}

    private static final double RANGE = 160.0D;

    public static void pillar(
        final ServerLevel level, final Vec3 base, final float height, final float radius,
        final int coreRgb, final int hullRgb, final int life, final float spin
    ) {
        beam(level, base, new Vec3(0.0D, 1.0D, 0.0D), height, radius, coreRgb, hullRgb, life, spin, HullBeamPayload.BEAM);
    }

    public static void beam(
        final ServerLevel level, final Vec3 base, final Vec3 dir, final float length, final float radius,
        final int coreRgb, final int hullRgb, final int life, final float spin, final int style
    ) {
        Vec3 d = dir.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : dir.normalize();
        send(level, base, new HullBeamPayload(base.x, base.y, base.z, (float) d.x, (float) d.y, (float) d.z,
            length, radius, 0xFF000000 | coreRgb, 0xFF000000 | hullRgb, life, spin, style));
    }

    public static void cube(
        final ServerLevel level, final Vec3 center, final float edge,
        final int coreRgb, final int hullRgb, final int life, final float spin
    ) {
        send(level, center, new HullBeamPayload(center.x, center.y, center.z, 0.0F, 1.0F, 0.0F,
            edge, edge * 0.5F, 0xFF000000 | coreRgb, 0xFF000000 | hullRgb, life, spin, HullBeamPayload.CUBE));
    }

    private static void send(final ServerLevel level, final Vec3 at, final HullBeamPayload payload) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) <= RANGE * RANGE) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
