package com.aura.lamplight.patchwork.sit;

import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import org.jspecify.annotations.Nullable;

public final class SitManager {
    private static final double SIT_Y_OFFSET = 1.0D;

    private SitManager() {}

    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            SitCommand.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(SitManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            PlayerAnimationTracker.clearSitAnimation(handler.getPlayer()));
    }

    public static boolean isSitting(final ServerPlayer player) {
        return player.getPose() == Pose.SITTING;
    }

    public static Identifier sit(final ServerPlayer player, final @Nullable Identifier requestedAnimation) {
        Identifier animationId = requestedAnimation != null
            ? requestedAnimation
            : PlayerAnimationTracker.rollSitAnimation();
        if (!PlayerAnimationTracker.isSitAnimation(animationId)) {
            throw new IllegalArgumentException("Not a sit animation: " + animationId);
        }

        boolean wasSitting = isSitting(player);
        PlayerAnimationTracker.setSitAnimation(player, animationId);
        if (!wasSitting) {
            player.teleportTo(player.getX(), player.getY() - SIT_Y_OFFSET, player.getZ());
        }
        player.setPose(Pose.SITTING);
        player.refreshDimensions();
        player.setLastClientInput(Input.EMPTY);
        return animationId;
    }

    public static void stand(final ServerPlayer player) {
        PlayerAnimationTracker.clearSitAnimation(player);
        if (player.getPose() == Pose.SITTING) {
            player.setPose(Pose.STANDING);
            player.teleportTo(player.getX(), player.getY() + SIT_Y_OFFSET, player.getZ());
            player.refreshDimensions();
        }
    }

    private static void tick(final MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isSitting(player)) {
                continue;
            }
            if (shouldStand(player)) {
                stand(player);
            }
        }
    }

    private static boolean shouldStand(final ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
            || player.isSleeping() || player.isFallFlying() || player.isAutoSpinAttack()) {
            return true;
        }
        Input input = player.getLastClientInput();
        return input.forward() || input.backward() || input.left() || input.right()
            || input.jump() || input.shift() || input.sprint();
    }
}
