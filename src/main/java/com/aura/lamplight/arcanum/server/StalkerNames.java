package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class StalkerNames {
    private StalkerNames() {}

    public static final String ALIAS = "Somebody";

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    public static boolean wearsStalker(Entity entity) {
        return entity instanceof Player player && RebuildHandler.armorLvl(player, ArcanumEnchantments.STALKER) > 0;
    }

    public static boolean scopeActive() {
        return DEPTH.get() > 0;
    }

    public static Component alias() {
        return Component.literal(ALIAS);
    }

    public static void enter() {
        DEPTH.set(DEPTH.get() + 1);
    }

    public static void exit() {
        int d = DEPTH.get() - 1;
        if (d <= 0) {
            DEPTH.remove();
        } else {
            DEPTH.set(d);
        }
    }
}
