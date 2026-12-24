package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.journeyman.gear.Handling;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ShieldCooldowns {
    public static final float TICKS_PER_DAMAGE = 3.0F;
    public static final int MIN_TICKS = 6;
    public static final int MAX_TICKS = 60;

    public static volatile java.util.function.ToDoubleFunction<Player> cooldownScale = player -> 1.0D;

    private static final Map<UUID, long[]> LAST_HIT = new HashMap<>();

    private ShieldCooldowns() {}

    public static boolean isBlockingItem(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.BLOCKS_ATTACKS);
    }

    public static int ticksFor(float blockedDamage) {
        int raw = Math.round(blockedDamage * TICKS_PER_DAMAGE);
        return Math.max(MIN_TICKS, Math.min(MAX_TICKS, raw));
    }

    public static void extend(Player player, ItemStack stack, int ticks) {
        ItemCooldowns cooldowns = player.getCooldowns();
        int remaining = cooldowns instanceof TrackedCooldowns tracked ? tracked.lamplight$remainingTicks(stack) : 0;
        if (ticks > remaining) {
            cooldowns.addCooldown(stack, ticks);
        }
    }

    public static void onBlocked(Player player, ItemStack shield, float blockedDamage) {
        int ticks = Math.max(1, (int) Math.round(ticksFor(blockedDamage) * cooldownScale.applyAsDouble(player)
                * Handling.factor(shield, Handling.Type.DISABLE_COOLDOWN)));
        LAST_HIT.put(player.getUUID(), new long[] {player.level().getGameTime(), ticks});
        extend(player, shield, ticks);
    }

    public static int thisTickHitTicks(Player player) {
        long[] hit = LAST_HIT.get(player.getUUID());
        return hit != null && hit[0] == player.level().getGameTime() ? (int) hit[1] : 0;
    }

    public static void enforce(ServerPlayer player) {
        if (!player.isUsingItem()) {
            return;
        }
        ItemStack use = player.getUseItem();
        if (isBlockingItem(use) && player.getCooldowns().isOnCooldown(use)) {
            player.stopUsingItem();
        }
    }

    public static void clearPlayer(UUID id) {
        LAST_HIT.remove(id);
    }
}
