package com.aura.lamplight.puppeteer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

public final class MovementPoseState {
    private MovementPoseState() {}

    private static final int KICK_LINGER_TICKS = 4;

    private static final Set<UUID> SLIDING = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> WAVE_DASHING = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_KICK = new ConcurrentHashMap<>();

    public static void set(final ServerPlayer player, final boolean sliding, final boolean waveDashing) {
        toggle(SLIDING, player.getUUID(), sliding);
        toggle(WAVE_DASHING, player.getUUID(), waveDashing);
    }

    public static void wallKicked(final ServerPlayer player) {
        LAST_KICK.put(player.getUUID(), player.level().getGameTime());
    }

    public static boolean isSliding(final ServerPlayer player) {
        return SLIDING.contains(player.getUUID()) && !player.isInWater() && !player.isPassenger();
    }

    public static boolean isWaveDashing(final ServerPlayer player) {
        return WAVE_DASHING.contains(player.getUUID()) && !player.onGround() && !player.isInWater();
    }

    public static boolean isWallKicking(final ServerPlayer player) {
        Long last = LAST_KICK.get(player.getUUID());
        return last != null && !player.onGround() && player.level().getGameTime() - last < KICK_LINGER_TICKS;
    }

    static void forget(final UUID uuid) {
        SLIDING.remove(uuid);
        WAVE_DASHING.remove(uuid);
        LAST_KICK.remove(uuid);
    }

    private static void toggle(final Set<UUID> set, final UUID uuid, final boolean on) {
        if (on) {
            set.add(uuid);
        } else {
            set.remove(uuid);
        }
    }
}
