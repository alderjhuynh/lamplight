package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FlowGlideHandler {
    private static final java.util.Set<UUID> GLIDING = ConcurrentHashMap.newKeySet();

    private static final java.util.Map<UUID, Integer> LAST_GLIDE = new ConcurrentHashMap<>();
    private static final int ACTIVE_WINDOW_TICKS = 3;

    private FlowGlideHandler() {}

    public static boolean isActivelyGliding(ServerPlayer player) {
        Integer last = LAST_GLIDE.get(player.getUUID());
        return last != null && isGliding(player)
                && player.level().getServer().getTickCount() - last <= ACTIVE_WINDOW_TICKS;
    }

    public static boolean isGliding(ServerPlayer player) {
        return GLIDING.contains(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (p.onGround() || p.isFallFlying() || p.isInWater() || p.isInLava()) {
                GLIDING.remove(id);
            }
        }
    }

    public static void clear(UUID id) {
        GLIDING.remove(id);
        LAST_GLIDE.remove(id);
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.FlowGlidePayload.TYPE, (payload, context) ->
                context.server().execute(() -> handleGlide(context.player())));
    }

    private static void handleGlide(ServerPlayer player) {
        if (!MovementVerifier.verifyGlide(player)) return;

        GLIDING.add(player.getUUID());
        LAST_GLIDE.put(player.getUUID(), player.level().getServer().getTickCount());
    }
}
