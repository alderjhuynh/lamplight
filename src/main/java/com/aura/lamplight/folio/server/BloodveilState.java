package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.waypoints.ServerWaypointManager;
import net.minecraft.world.entity.Entity;

public final class BloodveilState {
    private BloodveilState() {}

    public static final AttachmentType<Boolean> VEILED = AttachmentRegistry.<Boolean>builder()
        .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
        .buildAndRegister(Folio.id("bloodveil_veiled"));

    public static void init() {
    }

    public static boolean isVeiled(final Entity entity) {
        return entity != null && Boolean.TRUE.equals(entity.getAttached(VEILED));
    }

    public static void set(final Entity entity, final boolean veiled) {
        if (veiled) {
            entity.setAttached(VEILED, Boolean.TRUE);
        } else {
            entity.removeAttached(VEILED);
        }
        if (entity instanceof ServerPlayer player && player.isAlive() && !player.isRemoved()) {
            refreshWaypoint(player);
        }
    }


    private static void refreshWaypoint(final ServerPlayer player) {
        ServerWaypointManager waypoints = player.level().getWaypointManager();
        waypoints.untrackWaypoint(player);
        if (player.isTransmittingWaypoint()) {
            waypoints.trackWaypoint(player);
        }
    }
}
