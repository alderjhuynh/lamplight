package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class StunHandler {

    public static final Identifier GENERIC = Arcanum.id("generic_stun");

    private static final class Stun {
        final ResourceKey<Level> dim;
        final Vec3 pos;
        final boolean hadNoAi;
        final boolean hadNoGravity;
        final Map<Identifier, Long> sources = new HashMap<>();
        boolean quiet;
        long clientUntil;

        Stun(ResourceKey<Level> dim, Vec3 pos, boolean hadNoAi, boolean hadNoGravity, boolean quiet) {
            this.dim = dim;
            this.pos = pos;
            this.hadNoAi = hadNoAi;
            this.hadNoGravity = hadNoGravity;
            this.quiet = quiet;
        }

        long until() {
            long best = 0L;
            for (long until : sources.values()) {
                best = Math.max(best, until);
            }
            return best;
        }
    }

    private static final Map<UUID, Stun> STUNS = new HashMap<>();
    private static final List<Consumer<LivingEntity>> ON_STUN = new ArrayList<>();

    private StunHandler() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> release(entity));
    }

    public static void onStun(Consumer<LivingEntity> listener) {
        ON_STUN.add(listener);
    }

    public static boolean isStunned(Entity entity) {
        return !STUNS.isEmpty() && STUNS.containsKey(entity.getUUID());
    }

    public static boolean isStunnedBy(Entity entity, Identifier source) {
        if (STUNS.isEmpty()) {
            return false;
        }
        Stun stun = STUNS.get(entity.getUUID());
        return stun != null && stun.sources.containsKey(source);
    }

    public static boolean canStun(Entity target) {
        return target instanceof LivingEntity living
                && living.isAlive()
                && !(target instanceof ArmorStand || target instanceof EnderDragon || target instanceof WitherBoss
                || target.isSpectator() || (target instanceof Player p && p.getAbilities().instabuild));
    }

    public static boolean stun(LivingEntity target, int ticks) {
        return stun(target, ticks, GENERIC, false);
    }

    public static boolean stun(LivingEntity target, int ticks, Identifier source) {
        return stun(target, ticks, source, false);
    }

    public static boolean stun(LivingEntity target, int ticks, Identifier source, boolean quiet) {
        if (!(target.level() instanceof ServerLevel level) || ticks <= 0 || !canStun(target)) {
            return false;
        }
        UUID id = target.getUUID();
        long now = level.getGameTime();
        long until = now + ticks;
        Stun stun = STUNS.get(id);
        boolean fresh = stun == null;
        if (fresh) {
            boolean hadNoAi = target instanceof Mob m && m.isNoAi();
            stun = new Stun(level.dimension(), target.position(), hadNoAi, target.isNoGravity(), quiet);
            STUNS.put(id, stun);
            if (target instanceof Mob mob) {
                mob.setNoAi(true);
                mob.getNavigation().stop();
            }
            target.setNoGravity(true);
            target.setDeltaMovement(Vec3.ZERO);
        } else {
            stun.quiet &= quiet;
        }
        stun.sources.merge(source, until, Math::max);

        if (target instanceof ServerPlayer sp && stun.until() > stun.clientUntil) {
            sendToClient(sp, (int) (stun.until() - now));
            stun.clientUntil = stun.until();
        }
        if (fresh) {
            for (Consumer<LivingEntity> listener : new ArrayList<>(ON_STUN)) {
                listener.accept(target);
            }
            if (!stun.quiet) {
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.9F, 0.55F);
                level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(),
                        14, 0.4, 0.4, 0.4, 0.2);
            }
        }
        return true;
    }

    public static void release(Entity entity, Identifier source) {
        Stun stun = STUNS.get(entity.getUUID());
        if (stun == null || stun.sources.remove(source) == null) {
            return;
        }
        if (stun.sources.isEmpty()) {
            STUNS.remove(entity.getUUID());
            finish(entity, stun);
        } else if (entity instanceof ServerPlayer sp && stun.until() < stun.clientUntil
                && sp.level() instanceof ServerLevel level) {
            sendToClient(sp, 0);
            sendToClient(sp, (int) Math.max(1L, stun.until() - level.getGameTime()));
            stun.clientUntil = stun.until();
        }
    }

    public static void release(Entity entity) {
        Stun stun = STUNS.remove(entity.getUUID());
        if (stun != null) {
            finish(entity, stun);
        }
    }

    public static void tick(MinecraftServer server) {
        if (STUNS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Stun>> it = STUNS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Stun> entry = it.next();
            Stun stun = entry.getValue();
            ServerLevel level = server.getLevel(stun.dim);
            Entity entity = level == null ? null : level.getEntity(entry.getKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                if (entity != null) {
                    finish(entity, stun);
                }
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            stun.sources.values().removeIf(until -> until <= now);
            if (stun.sources.isEmpty()) {
                finish(living, stun);
                it.remove();
                continue;
            }
            living.setDeltaMovement(Vec3.ZERO);
            if (!(living instanceof Player)) {
                living.setPos(stun.pos.x, stun.pos.y, stun.pos.z);
            }
            if (!stun.quiet && now % 4 == 0) {
                double angle = now * 0.5D;
                double y = living.getY() + living.getBbHeight() + 0.25D;
                for (int i = 0; i < 3; i++) {
                    double a = angle + i * (Math.PI * 2.0D / 3.0D);
                    level.sendParticles(ParticleTypes.CRIT, living.getX() + Math.cos(a) * 0.4, y,
                            living.getZ() + Math.sin(a) * 0.4, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    private static void finish(Entity entity, Stun stun) {
        restore(entity, stun);
        if (entity instanceof ServerPlayer sp) {
            sendToClient(sp, 0);
        }
    }

    private static void restore(Entity entity, Stun stun) {
        if (entity instanceof Mob mob && !stun.hadNoAi) {
            mob.setNoAi(false);
        }
        if (!stun.hadNoGravity) {
            entity.setNoGravity(false);
        }
    }

    private static void sendToClient(ServerPlayer player, int ticks) {
        if (player.connection != null) {
            ServerPlayNetworking.send(player, new ArcanumPackets.StunPayload(Math.max(0, ticks)));
        }
    }
}
