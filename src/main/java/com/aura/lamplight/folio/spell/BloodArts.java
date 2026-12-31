package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.BloodArtPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class BloodArts {
    private BloodArts() {}

    static void send(final ServerPlayer player, final int kind, final Vec3 a, final Vec3 b, final int ticks) {
        BloodArtPayload payload = new BloodArtPayload(player.getId(), kind, a, b, ticks);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }
}
