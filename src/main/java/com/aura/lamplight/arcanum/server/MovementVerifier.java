package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MovementVerifier {
    private MovementVerifier() {}

    private static final class State {
        long lastDashTick = -1_000_000L;
        boolean dashFresh = false;
        int budget = MovementTuning.DOUBLE_JUMP_MAX_BUDGET;
        long budgetTick = 0L;
        int boostTicks = 0;
        boolean glided = false;
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static long now = 0L;

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            State s = new State();
            s.budgetTick = now;
            return s;
        });
    }

    public static boolean verifyDash(ServerPlayer player) {
        if (!ArcanumEnchantmentHelper.hasDash(player)) return false;
        if (player.onGround() || player.isFallFlying() || FlowGlideHandler.isGliding(player)) return false;

        State s = state(player);
        int minSpacing = MovementTuning.DASH_COOLDOWN_TICKS - MovementTuning.LATENCY_TOLERANCE_TICKS;
        if (now - s.lastDashTick < minSpacing) return false;

        s.lastDashTick = now;
        s.dashFresh = true;
        player.applyPostImpulseGraceTime(MovementTuning.DASH_GRACE_TICKS);
        return true;
    }

    public static boolean verifyDoubleJump(ServerPlayer player) {
        if (!ArcanumEnchantmentHelper.hasDoubleJump(player)) return false;
        if (player.onGround()) return false;

        State s = state(player);
        long elapsed = Math.max(0L, now - s.budgetTick);
        s.budget = (int) Math.min(MovementTuning.DOUBLE_JUMP_MAX_BUDGET, s.budget + elapsed);
        s.budgetTick = now;

        if (s.budget < MovementTuning.DOUBLE_JUMP_COST - MovementTuning.LATENCY_TOLERANCE_TICKS) return false;
        s.budget = Math.max(0, s.budget - MovementTuning.DOUBLE_JUMP_COST);

        if ((player.isFallFlying() || FlowGlideHandler.isGliding(player))
                && ArcanumEnchantmentHelper.hasWavedashPrereqs(player)) {
            s.boostTicks += MovementTuning.EXTRA_BOOST_TICKS;
        }
        return true;
    }

    public static boolean verifyWallRunStart(ServerPlayer player) {
        if (!ArcanumEnchantmentHelper.hasWallrunPrereqs(player)) return false;
        if (player.onGround() || player.isFallFlying() || FlowGlideHandler.isGliding(player)) return false;
        if (player.isInWater() || player.isInLava()) return false;

        State s = state(player);
        int minSpacing = MovementTuning.DASH_COOLDOWN_TICKS - MovementTuning.LATENCY_TOLERANCE_TICKS;
        if (now - s.lastDashTick < minSpacing) return false;

        s.lastDashTick = now;
        s.dashFresh = false;
        player.applyPostImpulseGraceTime(MovementTuning.WALLRUN_GRACE_TICKS);
        return true;
    }

    public static boolean verifySkimCharge(ServerPlayer player) {
        if (!ArcanumEnchantmentHelper.hasSkimPrereqs(player)) return false;

        State s = state(player);
        long elapsed = Math.max(0L, now - s.budgetTick);
        s.budget = (int) Math.min(MovementTuning.DOUBLE_JUMP_MAX_BUDGET, s.budget + elapsed);
        s.budgetTick = now;

        if (s.budget < MovementTuning.DOUBLE_JUMP_COST - MovementTuning.LATENCY_TOLERANCE_TICKS) return false;
        s.budget = Math.max(0, s.budget - MovementTuning.DOUBLE_JUMP_COST);
        return true;
    }

    public static boolean verifyBoostClaim(ServerPlayer player, boolean claimed) {
        State s = state(player);
        if (!claimed || !ArcanumEnchantmentHelper.hasWavedashPrereqs(player)) {
            endBoost(s);
            return false;
        }
        if (s.boostTicks > 0) return true;

        boolean recentDash = s.dashFresh
                && now - s.lastDashTick <= MovementTuning.WAVEDASH_START_WINDOW_TICKS
                + MovementTuning.LATENCY_TOLERANCE_TICKS;
        if (recentDash) {
            s.dashFresh = false;
            s.glided = false;
            s.boostTicks = MovementTuning.BOOST_DURATION_TICKS + MovementTuning.LATENCY_TOLERANCE_TICKS;
            return true;
        }
        return false;
    }

    public static boolean verifyGlide(ServerPlayer player) {
        if (!ArcanumEnchantmentHelper.hasFlowGlidePrereqs(player)) return false;
        if (player.onGround() || player.isFallFlying()) return false;
        if (player.isInWater() || player.isInLava()) return false;

        State s = state(player);
        if (s.boostTicks <= 0) return false;

        s.glided = true;
        player.applyPostImpulseGraceTime(MovementTuning.GLIDE_GRACE_TICKS);
        return true;
    }

    public static void tick(MinecraftServer server) {
        now++;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            State s = STATES.get(p.getUUID());
            if (s == null || s.boostTicks <= 0) continue;

            s.boostTicks--;
            if (s.glided && p.onGround()) s.boostTicks = 0;
            if (!ArcanumEnchantmentHelper.hasWavedashPrereqs(p)) s.boostTicks = 0;

            if (s.boostTicks == 0) {
                s.glided = false;
                AerodynamicsHandler.setBoostModifier(p, false);
            }
        }
    }

    public static void clear(UUID id) {
        STATES.remove(id);
    }

    private static void endBoost(State s) {
        s.boostTicks = 0;
        s.glided = false;
    }
}
