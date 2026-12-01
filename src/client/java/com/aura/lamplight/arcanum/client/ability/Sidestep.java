package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class Sidestep {
    private static final int DOUBLE_TAP_WINDOW_TICKS = 7;
    private static final int COOLDOWN_TICKS = 20;

    private static int clock = 0;
    private static int cooldown = 0;
    private static final int[] lastPress = {-100, -100, -100};
    private static final boolean[] wasDown = new boolean[3];

    public static void tick(Minecraft client) {
        clock++;
        if (cooldown > 0) cooldown--;

        LocalPlayer player = client.player;
        if (player == null || ArcanumEnchantmentHelper.armorLevel(player, ArcanumEnchantments.SIDESTEP) <= 0) {
            for (int i = 0; i < wasDown.length; i++) wasDown[i] = false;
            return;
        }

        KeyMapping[] keys = {client.options.keyLeft, client.options.keyRight, client.options.keyDown};
        for (int i = 0; i < keys.length; i++) {
            boolean down = keys[i].isDown();
            if (down && !wasDown[i]) {
                if (clock - lastPress[i] <= DOUBLE_TAP_WINDOW_TICKS && cooldown <= 0 && canDodge(player)) {
                    try {
                        ClientPlayNetworking.send(new ArcanumPackets.SidestepPayload(i));
                    } catch (Exception ignored) {}
                    cooldown = COOLDOWN_TICKS;
                    lastPress[i] = -100;
                } else {
                    lastPress[i] = clock;
                }
            }
            wasDown[i] = down;
        }
    }

    private static boolean canDodge(LocalPlayer player) {
        return !player.isPassenger() && !player.isFallFlying() && !player.isSpectator() && !player.isInWater();
    }
}
