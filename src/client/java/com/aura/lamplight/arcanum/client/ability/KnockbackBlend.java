package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.MovementTuning;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class KnockbackBlend {
    private KnockbackBlend() {}

    public static void apply(LocalPlayer player, double pushX, double pushZ) {
        if (player == null) return;
        Vec3 v = player.getDeltaMovement();
        double keep = MovementTuning.KNOCKBACK_KEEP;
        double power = Math.sqrt(pushX * pushX + pushZ * pushZ);
        double y = player.onGround() ? Math.min(0.4D, v.y * keep + power) : v.y;
        player.setDeltaMovement(v.x * keep - pushX, y, v.z * keep - pushZ);
    }
}
