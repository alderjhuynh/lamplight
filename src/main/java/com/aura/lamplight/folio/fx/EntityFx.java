package com.aura.lamplight.folio.fx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class EntityFx {
    private EntityFx() {}

    public enum Kind {
        OUTLINE,
        WHITEOUT,
        CHAINS,
        ASTRAL_EYE;

        public static Kind byOrdinal(final int ordinal) {
            Kind[] all = values();
            return all[Math.floorMod(ordinal, all.length)];
        }
    }

    private record Key(UUID entity, Kind kind, Identifier source) {}

    private static final class Entry {
        final ResourceKey<Level> dim;
        @SuppressWarnings("unused")
        int entityId;
        int argb;
        long until;
        long lastSent;

        Entry(final ResourceKey<Level> dim, final int entityId) {
            this.dim = dim;
            this.entityId = entityId;
        }
    }

    private static final int RESEND_EVERY = 20;
    private static final Map<Key, Entry> ACTIVE = new HashMap<>();

    public static void initialize() {
        EntityFxPayload.initialize();
        ServerTickEvents.END_SERVER_TICK.register(EntityFx::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    public static void set(final LivingEntity entity, final Kind kind, final Identifier source, final int argb, final int ticks) {
        if (!(entity.level() instanceof ServerLevel level) || ticks <= 0) {
            return;
        }
        Entry entry = ACTIVE.computeIfAbsent(new Key(entity.getUUID(), kind, source),
            k -> new Entry(level.dimension(), entity.getId()));
        entry.entityId = entity.getId();
        entry.argb = argb;
        entry.until = level.getGameTime() + ticks;
        entry.lastSent = level.getGameTime();
        send(entity, kind, source, argb, ticks);
    }

    public static void clear(final Entity entity, final Kind kind, final Identifier source) {
        Entry removed = ACTIVE.remove(new Key(entity.getUUID(), kind, source));
        if (removed != null) {
            send(entity, kind, source, 0, 0);
        }
    }

    public static void clearAll(final Entity entity, final Identifier source) {
        for (Kind kind : Kind.values()) {
            clear(entity, kind, source);
        }
    }

    public static boolean has(final Entity entity, final Kind kind, final Identifier source) {
        return !ACTIVE.isEmpty() && ACTIVE.containsKey(new Key(entity.getUUID(), kind, source));
    }

    private static void send(final Entity entity, final Kind kind, final Identifier source, final int argb, final int ticks) {
        EntityFxPayload payload = new EntityFxPayload(entity.getId(), kind.ordinal(), source.toString(), argb, ticks);
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            ServerPlayNetworking.send(player, payload);
        }
        if (entity instanceof ServerPlayer self && self.connection != null) {
            ServerPlayNetworking.send(self, payload);
        }
    }

    private static void tick(final MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        for (Map.Entry<Key, Entry> mapEntry : new ArrayList<>(ACTIVE.entrySet())) {
            Key key = mapEntry.getKey();
            Entry entry = mapEntry.getValue();
            ServerLevel level = server.getLevel(entry.dim);
            Entity entity = level == null ? null : level.getEntity(key.entity());
            if (entity == null) {
                ACTIVE.remove(key);
                continue;
            }
            if (!entity.isAlive() || now >= entry.until) {
                ACTIVE.remove(key);
                send(entity, key.kind(), key.source(), 0, 0);
                continue;
            }
            if (now - entry.lastSent >= RESEND_EVERY) {
                entry.lastSent = now;
                entry.entityId = entity.getId();
                send(entity, key.kind(), key.source(), entry.argb, (int) (entry.until - now));
            }
        }
    }
}
