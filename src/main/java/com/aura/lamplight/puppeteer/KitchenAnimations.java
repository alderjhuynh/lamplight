package com.aura.lamplight.puppeteer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public final class KitchenAnimations {
    private KitchenAnimations() {}

    private static final int STIR_LINGER_TICKS = 12;

    private static final Map<UUID, Long> LAST_STIR = new ConcurrentHashMap<>();

    public static void act(final ServerPlayer player, final String action) {
        if ("stir".equals(action)) {
            LAST_STIR.put(player.getUUID(), player.level().getGameTime());
            return;
        }
        String name = switch (action) {
            case "chop", "carve" -> "kitchen_chop";
            case "toss" -> "kitchen_toss";
            case "scoop", "fill" -> "kitchen_scoop";
            case "place", "offer", "assemble", "hang" -> "kitchen_place";
            case "take", "take_back" -> "kitchen_take";
            default -> null;
        };
        if (name != null) {
            PlayerActionAnimations.play(player, name, InteractionHand.MAIN_HAND);
        }
    }

    public static boolean isStirring(final ServerPlayer player) {
        Long last = LAST_STIR.get(player.getUUID());
        return last != null && player.level().getGameTime() - last < STIR_LINGER_TICKS;
    }

    static void forget(final UUID uuid) {
        LAST_STIR.remove(uuid);
    }
}
