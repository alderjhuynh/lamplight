package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SpellKit {
    private SpellKit() {}


    public static void fail(final Player player, final String key) {
        FolioCastHandler.markFizzled(player);
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("message.lamplight.spell." + key).withStyle(ChatFormatting.RED), true);
        }
    }


    public static int stacks(final LivingEntity entity, final SchoolStatus status) {
        return SchoolEffects.stacks(entity, status);
    }

    public static int consume(final LivingEntity entity, final SchoolStatus status) {
        int stacks = stacks(entity, status);
        if (stacks > 0) {
            entity.removeEffect(status.effect());
        }
        return stacks;
    }


    public static void sound(final ServerLevel level, final Vec3 at, final SoundEvent sound, final float volume, final float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void sound(final ServerLevel level, final Entity at, final SoundEvent sound, final float volume, final float pitch) {
        sound(level, at.position(), sound, volume, pitch);
    }


    private static final class Task {
        int delay;
        final BooleanSupplier body;

        Task(final int delay, final BooleanSupplier body) {
            this.delay = delay;
            this.body = body;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static boolean registered;

    private static void ensure() {
        if (!registered) {
            registered = true;
            ServerTickEvents.END_SERVER_TICK.register(server -> tick());
            ServerLifecycleEvents.SERVER_STOPPED.register(server -> TASKS.clear());
        }
    }

    private static void tick() {
        if (TASKS.isEmpty()) {
            return;
        }
        for (Task task : new ArrayList<>(TASKS)) {
            if (!TASKS.contains(task)) {
                continue;
            }
            if (task.delay > 0) {
                task.delay--;
                continue;
            }
            boolean again;
            try {
                again = task.body.getAsBoolean();
            } catch (RuntimeException e) {
                com.aura.lamplight.folio.Folio.LOGGER.error("Spell task failed", e);
                again = false;
            }
            if (!again) {
                TASKS.remove(task);
            }
        }
    }

    public static void later(final int delay, final Runnable body) {
        ensure();
        TASKS.add(new Task(delay, () -> {
            body.run();
            return false;
        }));
    }

    public static void every(final int delay, final BooleanSupplier body) {
        ensure();
        TASKS.add(new Task(delay, body));
    }
}
