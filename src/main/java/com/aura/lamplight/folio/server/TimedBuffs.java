package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.spell.Spell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public final class TimedBuffs {
    private TimedBuffs() {}

    private static final Map<UUID, Map<Identifier, Buff>> ACTIVE = new HashMap<>();

    public interface Listener {
        default void onTick(final ServerPlayer player, final Buff buff) {
        }

        default void onEnd(final ServerPlayer player, final Buff buff, final boolean expired) {
        }
    }

    public static final class Buff {
        public final Spell spell;
        public final int level;
        public final long startTick;
        public final int durationTicks;
        public @Nullable Object state;
        long endTick;
        final @Nullable Listener listener;
        @Nullable ServerBossEvent bar;

        Buff(final Spell spell, final int level, final long startTick, final int durationTicks, final @Nullable Listener listener) {
            this.spell = spell;
            this.level = level;
            this.startTick = startTick;
            this.durationTicks = durationTicks;
            this.endTick = startTick + durationTicks;
            this.listener = listener;
        }

        public long endTick() {
            return endTick;
        }

        public int remainingTicks(final long now) {
            return (int) Math.max(0L, endTick - now);
        }

        public void extendTo(final long newEndTick) {
            this.endTick = newEndTick;
        }
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(TimedBuffs::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> endAll(handler.getPlayer(), false));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                endAll(player, false);
            }
            ACTIVE.clear();
        });
    }

    public static Buff start(
        final ServerPlayer player,
        final Spell spell,
        final int level,
        final int durationTicks,
        final boolean bar,
        final @Nullable Listener listener
    ) {
        Map<Identifier, Buff> mine = ACTIVE.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        Buff previous = mine.remove(spell.id());
        if (previous != null) {
            finish(player, previous, false);
        }

        long now = player.level().getGameTime();
        Buff buff = new Buff(spell, level, now, durationTicks, listener);
        if (bar) {
            buff.bar = new ServerBossEvent(
                UUID.randomUUID(), barName(buff, now), colorOf(spell), BossEvent.BossBarOverlay.PROGRESS);
            buff.bar.setProgress(1.0F);
            buff.bar.addPlayer(player);
        }
        mine.put(spell.id(), buff);
        return buff;
    }

    public static @Nullable Buff get(final Entity entity, final Spell spell) {
        Map<Identifier, Buff> mine = ACTIVE.get(entity.getUUID());
        return mine == null ? null : mine.get(spell.id());
    }

    public static boolean active(final Entity entity, final Spell spell) {
        return get(entity, spell) != null;
    }

    public static int level(final Entity entity, final Spell spell) {
        Buff buff = get(entity, spell);
        return buff == null ? 0 : buff.level;
    }

    public static void end(final ServerPlayer player, final Spell spell) {
        Map<Identifier, Buff> mine = ACTIVE.get(player.getUUID());
        if (mine == null) {
            return;
        }
        Buff buff = mine.remove(spell.id());
        if (buff != null) {
            finish(player, buff, false);
        }
        if (mine.isEmpty()) {
            ACTIVE.remove(player.getUUID());
        }
    }

    public static void endAll(final ServerPlayer player, final boolean expired) {
        Map<Identifier, Buff> mine = ACTIVE.remove(player.getUUID());
        if (mine == null) {
            return;
        }
        for (Buff buff : new ArrayList<>(mine.values())) {
            finish(player, buff, expired);
        }
    }

    private static void tick(final MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        for (UUID owner : new ArrayList<>(ACTIVE.keySet())) {
            Map<Identifier, Buff> mine = ACTIVE.get(owner);
            if (mine == null) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(owner);
            if (player == null) {
                for (Buff buff : mine.values()) {
                    if (buff.bar != null) {
                        buff.bar.removeAllPlayers();
                    }
                }
                ACTIVE.remove(owner);
                continue;
            }

            long now = player.level().getGameTime();
            List<Buff> snapshot = new ArrayList<>(mine.values());
            boolean dead = !player.isAlive() || player.isRemoved();
            for (Buff buff : snapshot) {
                if (mine.get(buff.spell.id()) != buff) {
                    continue;
                }
                if (dead) {
                    mine.remove(buff.spell.id());
                    finish(player, buff, false);
                    continue;
                }
                if (now >= buff.endTick) {
                    mine.remove(buff.spell.id());
                    finish(player, buff, true);
                    continue;
                }
                if (buff.listener != null) {
                    buff.listener.onTick(player, buff);
                }
                if (buff.bar != null) {
                    buff.bar.setProgress(Mth.clamp(buff.remainingTicks(now) / (float) Math.max(1, buff.durationTicks), 0.0F, 1.0F));
                    buff.bar.setName(barName(buff, now));
                }
            }
            if (mine.isEmpty()) {
                ACTIVE.remove(owner);
            }
        }
    }

    private static void finish(final ServerPlayer player, final Buff buff, final boolean expired) {
        if (buff.bar != null) {
            buff.bar.removeAllPlayers();
        }
        if (buff.listener != null) {
            buff.listener.onEnd(player, buff, expired);
        }
    }

    private static Component barName(final Buff buff, final long now) {
        return Component.translatable("bossbar.lamplight.buff", buff.spell.name(), (buff.remainingTicks(now) + 19) / 20);
    }

    private static BossEvent.BossBarColor colorOf(final Spell spell) {
        return switch (spell.school()) {
            case ICE -> BossEvent.BossBarColor.BLUE;
            case LIGHTNING -> BossEvent.BossBarColor.YELLOW;
            case NATURE -> BossEvent.BossBarColor.GREEN;
            case ARCANE -> BossEvent.BossBarColor.PURPLE;
            case FLAME -> BossEvent.BossBarColor.RED;
            case BLOOD -> BossEvent.BossBarColor.RED;
            case WIND -> BossEvent.BossBarColor.WHITE;
            case HOLY -> BossEvent.BossBarColor.YELLOW;
        };
    }
}
