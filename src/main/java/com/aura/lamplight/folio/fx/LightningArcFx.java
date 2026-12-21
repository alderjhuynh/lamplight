package com.aura.lamplight.folio.fx;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class LightningArcFx {
    private LightningArcFx() {}

    public static final int LIFE_TICKS = 12;

    public static final int DRAW_TICKS = 3;

    public static final double HALF_WIDTH_PER_WIDTH = 0.7D;

    public static final int SCROLL_DEEP = 0x134D8D;
    public static final int SCROLL_BLUE = 0x4488C9;
    public static final int SCROLL_SKY = 0x5DA8DD;
    public static final int SCROLL_HOT = 0x8CFAFD;

    private static final double RANGE = 128.0D;

    public static void arc(final ServerLevel level, final Vec3 from, final Vec3 to, final float width) {
        LightningArcPayload payload = new LightningArcPayload(
            from.x, from.y, from.z, to.x, to.y, to.z, width, level.getRandom().nextInt());
        double range = RANGE * RANGE;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(from) <= range || player.distanceToSqr(to) <= range) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
