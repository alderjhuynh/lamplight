package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.client.StunClient;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.aura.lamplight.arcanum.server.ZephyrState;
import com.aura.lamplight.folio.effect.Frozen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class DodgeRoll {
    private static final double[] SPEEDS = {
            0.38D, 0.42D, 0.42D,                                                 // dive
            0.40D, 0.40D, 0.38D, 0.36D, 0.34D, 0.30D, 0.26D,      // roll
            0.18D, 0.12D, 0.08D, 0.04D                                      // recover
    };

    private static final int TAP_WINDOW_TICKS = 7;

    private static int tick = -1;
    private static int heldTicks = -1;
    private static double dirX = 0.0D;
    private static double dirZ = 0.0D;
    private static boolean wasSneaking = false;

    private DodgeRoll() {}

    public static boolean locksInput() {
        return tick >= 0;
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            reset();
            return;
        }
        if (tick >= 0) {
            advance(player);
            return;
        }

        Input input = player.input.keyPresses;
        boolean sneak = input.shift();
        boolean pressed = sneak && !wasSneaking;
        boolean released = !sneak && wasSneaking;
        wasSneaking = sneak;

        int forward = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        int left = (input.left() ? 1 : 0) - (input.right() ? 1 : 0);
        boolean valid = client.gui.screen() == null && player.onGround() && !Slide.isSliding()
                && (forward != 0 || left != 0);

        if (pressed) {
            heldTicks = valid ? 0 : -1;
            return;
        }
        if (heldTicks < 0) return;
        if (!valid || ++heldTicks > TAP_WINDOW_TICKS) {
            heldTicks = -1;
            return;
        }
        if (!released) return;
        heldTicks = -1;
        if (canRoll(player)) start(client, player, forward, left);
    }

    private static void start(Minecraft client, LocalPlayer player, int forward, int left) {
        float yaw = player.getYRot() - (float) Math.toDegrees(Math.atan2(left, forward));
        double radians = Math.toRadians(yaw);
        dirX = -Math.sin(radians);
        dirZ = Math.cos(radians);
        tick = 0;

        try {
            ClientPlayNetworking.send(new ArcanumPackets.DodgeRollPayload(yaw));
        } catch (Exception ignored) {}

        player.stopUsingItem();
        player.setSprinting(false);
        if (client.gameMode != null) client.gameMode.stopDestroyBlock();

        advance(player);
    }

    private static void advance(LocalPlayer player) {
        if (tick >= SPEEDS.length || !player.isAlive()) {
            tick = -1;
            return;
        }
        if (!interrupted(player)) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(dirX * SPEEDS[tick], motion.y, dirZ * SPEEDS[tick]);
        }
        tick++;
    }

    private static void reset() {
        tick = -1;
        heldTicks = -1;
        wasSneaking = false;
    }

    private static boolean interrupted(LocalPlayer player) {
        return !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying || player.isInWater() || player.isInLava()
                || StunClient.active() || Frozen.is(player);
    }

    private static boolean canRoll(LocalPlayer player) {
        ItemStack piece = ZephyrState.wornPiece(player);
        return !piece.isEmpty() && !player.getCooldowns().isOnCooldown(piece)
                && !ZephyrState.isCoolingDown(player, 0)
                && !interrupted(player) && !player.onClimbable() && !player.isSleeping() && !Skim.isActive();
    }
}
