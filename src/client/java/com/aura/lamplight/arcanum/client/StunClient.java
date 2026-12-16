package com.aura.lamplight.arcanum.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class StunClient {

    private static int remaining;

    private StunClient() {
    }

    public static void accept(int ticks) {
        if (ticks <= 0) {
            remaining = 0;
            return;
        }
        remaining = Math.max(remaining, ticks);
    }

    public static boolean active() {
        return remaining > 0;
    }

    public static void clear() {
        remaining = 0;
    }

    public static void tick(Minecraft minecraft) {
        if (remaining <= 0) {
            return;
        }
        remaining--;
        if (minecraft.player != null) {
            minecraft.player.setDeltaMovement(Vec3.ZERO);
        }
    }
}
