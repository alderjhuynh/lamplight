package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class MovementPoseReporter {
    private MovementPoseReporter() {}

    private static boolean sliding = false;
    private static boolean waveDashing = false;

    public static void tick(Minecraft client) {
        if (client.player == null) {
            sliding = false;
            waveDashing = false;
            return;
        }
        boolean nowSliding = Slide.isSliding();
        boolean nowDashing = WaveDash.isBoosted();
        if (nowSliding == sliding && nowDashing == waveDashing) {
            return;
        }
        sliding = nowSliding;
        waveDashing = nowDashing;
        if (ClientPlayNetworking.canSend(ArcanumPackets.MovementPosePayload.TYPE)) {
            ClientPlayNetworking.send(new ArcanumPackets.MovementPosePayload(sliding, waveDashing));
        }
    }
}
