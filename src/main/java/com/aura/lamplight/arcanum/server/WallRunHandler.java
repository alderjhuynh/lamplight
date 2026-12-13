package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WallRunHandler {
    private WallRunHandler() {}

    private static final class Run {
        int grip = MovementTuning.WALLRUN_GRIP_TICKS + MovementTuning.LATENCY_TOLERANCE_TICKS;
        int sinceKeepAlive = 0;
    }

    private static final Map<UUID, Run> RUNS = new ConcurrentHashMap<>();

    public static boolean isRunning(ServerPlayer player) {
        return RUNS.containsKey(player.getUUID());
    }

    public static void clear(UUID id) {
        RUNS.remove(id);
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.WallRunPayload.TYPE, (payload, context) ->
                context.server().execute(() -> handle(context.player(), payload)));
    }

    private static void handle(ServerPlayer player, ArcanumPackets.WallRunPayload payload) {
        switch (payload.phase()) {
            case ArcanumPackets.WallRunPayload.START -> {
                if (RUNS.containsKey(player.getUUID())) return;
                if (!touchingWall(player)) return;
                if (!MovementVerifier.verifyWallRunStart(player)) return;
                RUNS.put(player.getUUID(), new Run());
                player.resetFallDistance();
            }
            case ArcanumPackets.WallRunPayload.KEEP -> {
                Run run = RUNS.get(player.getUUID());
                if (run == null) return;
                if (!ArcanumEnchantmentHelper.hasWallrunPrereqs(player) || !touchingWall(player)) {
                    RUNS.remove(player.getUUID());
                    return;
                }
                run.sinceKeepAlive = 0;
                player.resetFallDistance();
                player.applyPostImpulseGraceTime(MovementTuning.WALLRUN_GRACE_TICKS);
            }
            default -> {
                RUNS.remove(player.getUUID());
                if (payload.phase() == ArcanumPackets.WallRunPayload.END) {
                    player.applyPostImpulseGraceTime(MovementTuning.WALLRUN_GRACE_TICKS);
                }
            }
        }
    }

    private static boolean touchingWall(ServerPlayer player) {
        AABB box = player.getBoundingBox();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            AABB probe = box.move(dir.getStepX() * MovementTuning.WALLRUN_SERVER_WALL_REACH, 0.0D,
                    dir.getStepZ() * MovementTuning.WALLRUN_SERVER_WALL_REACH);
            if (!player.level().noCollision(player, probe)) {
                return true;
            }
        }
        return false;
    }

    public static void tick(MinecraftServer server) {
        if (RUNS.isEmpty()) return;
        for (Map.Entry<UUID, Run> entry : RUNS.entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            Run run = entry.getValue();
            if (p == null || !p.isAlive() || p.onGround() || p.isInWater() || p.isInLava() || p.isFallFlying()
                    || p.isPassenger() || --run.grip <= 0
                    || ++run.sinceKeepAlive > MovementTuning.WALLRUN_KEEPALIVE_TIMEOUT_TICKS
                    || !ArcanumEnchantmentHelper.hasWallrunPrereqs(p)) {
                RUNS.remove(entry.getKey());
            }
        }
    }
}
