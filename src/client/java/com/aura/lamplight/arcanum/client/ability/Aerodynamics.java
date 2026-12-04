package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class Aerodynamics {
    private static boolean lastBoosted = false;

    private Aerodynamics() {}

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            lastBoosted = false;
            return;
        }

        boolean boosted = ArcanumEnchantmentHelper.hasAerodynamics(player) && WaveDash.isBoosted();
        if (boosted) {
            send(boosted);
        } else if (lastBoosted) {
            send(false);
        }
        lastBoosted = boosted;
    }

    private static void send(boolean boosted) {
        try {
            ClientPlayNetworking.send(new ArcanumPackets.AerodynamicsPayload(boosted));
        } catch (Exception ignored) {}
    }
}
