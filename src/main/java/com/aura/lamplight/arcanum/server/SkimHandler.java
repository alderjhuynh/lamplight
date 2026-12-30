package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SkimHandler {
    private SkimHandler() {}

    private static final class State {
        int sinceKeepAlive = 0;
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    public static boolean isActive(ServerPlayer player) {
        return STATES.containsKey(player.getUUID());
    }

    public static void clear(UUID id) {
        STATES.remove(id);
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.SkimPayload.TYPE, (payload, context) ->
                context.server().execute(() -> handle(context.player(), payload)));
    }

    public static boolean isSkimming(ServerPlayer player) {
        return STATES.containsKey(player.getUUID());
    }

    private static void handle(ServerPlayer player, ArcanumPackets.SkimPayload payload) {
        switch (payload.phase()) {
            case ArcanumPackets.SkimPayload.START -> start(player);
            case ArcanumPackets.SkimPayload.KEEP -> keep(player);
            default -> {
                STATES.remove(player.getUUID());
                player.applyPostImpulseGraceTime(MovementTuning.SKIM_GRACE_TICKS);
            }
        }
    }

    private static void start(ServerPlayer player) {
        if (STATES.containsKey(player.getUUID())) return;
        if (player.isFallFlying() || player.isInLava() || player.isPassenger()
                || FlowGlideHandler.isGliding(player)) return;
        if (!ArcanumEnchantmentHelper.hasSkimPrereqs(player)) return;
        if (!nearWaterSurface(player)) return;
        if (!MovementVerifier.verifySkimCharge(player)) return;

        STATES.put(player.getUUID(), new State());
        player.resetFallDistance();
        player.applyPostImpulseGraceTime(MovementTuning.SKIM_GRACE_TICKS);
    }

    private static void keep(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null) return;
        if (!ArcanumEnchantmentHelper.hasSkimPrereqs(player) || !nearWaterSurface(player)) {
            STATES.remove(player.getUUID());
            return;
        }
        state.sinceKeepAlive = 0;
        player.resetFallDistance();
        player.applyPostImpulseGraceTime(MovementTuning.SKIM_GRACE_TICKS);
    }

    private static boolean nearWaterSurface(ServerPlayer player) {
        if (player.isUnderWater()) return false;
        BlockPos feet = player.blockPosition();
        int reach = (int) Math.ceil(MovementTuning.SKIM_ENTRY_REACH) + 1;
        for (int dy = 1; dy >= -reach; dy--) {
            BlockPos pos = feet.offset(0, dy, 0);
            if (player.level().getFluidState(pos).is(FluidTags.WATER)
                    && !player.level().getFluidState(pos.above()).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    public static void tick(MinecraftServer server) {
        if (STATES.isEmpty()) return;
        for (Map.Entry<UUID, State> entry : STATES.entrySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            State s = entry.getValue();
            if (p == null || !p.isAlive() || p.isFallFlying() || p.isInLava() || p.isPassenger()
                    || ++s.sinceKeepAlive > MovementTuning.SKIM_KEEPALIVE_TIMEOUT_TICKS
                    || !ArcanumEnchantmentHelper.hasSkimPrereqs(p)) {
                STATES.remove(entry.getKey());
            }
        }
    }
}
