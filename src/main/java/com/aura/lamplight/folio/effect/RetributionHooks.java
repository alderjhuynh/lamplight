package com.aura.lamplight.folio.effect;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

public final class RetributionHooks {
    private RetributionHooks() {}

    @FunctionalInterface
    public interface Listener {
        void onRetribution(ServerLevel level, LivingEntity target, @Nullable LivingEntity source);
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();

    public static void register(final Listener listener) {
        LISTENERS.add(listener);
    }

    public static void fire(final ServerLevel level, final LivingEntity target, final @Nullable LivingEntity source) {
        for (Listener listener : new ArrayList<>(LISTENERS)) {
            listener.onRetribution(level, target, source);
        }
    }
}
