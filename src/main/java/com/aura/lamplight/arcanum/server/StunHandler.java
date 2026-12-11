package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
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

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class StunHandler {

    private record Stun(ResourceKey<Level> dim, long until, Vec3 pos, boolean hadNoAi, boolean hadNoGravity) {}

    private static final Map<UUID, Stun> STUNS = new HashMap<>();

    private StunHandler() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> release(entity));
    }

    public static boolean isStunned(Entity entity) {
        return STUNS.containsKey(entity.getUUID());
    }

    public static void stun(LivingEntity target, int ticks) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || ticks <= 0) {
            return;
        }
        if (target instanceof ArmorStand || target instanceof EnderDragon || target instanceof WitherBoss
                || target.isSpectator() || (target instanceof Player p && p.getAbilities().instabuild)) {
            return;
        }
        UUID id = target.getUUID();
        long now = level.getGameTime();
        long until = now + ticks;
        Stun existing = STUNS.get(id);
        boolean fresh = existing == null;
        if (fresh) {
            boolean hadNoAi = target instanceof Mob m && m.isNoAi();
            STUNS.put(id, new Stun(level.dimension(), until, target.position(), hadNoAi, target.isNoGravity()));
            if (target instanceof Mob mob) {
                mob.setNoAi(true);
                mob.getNavigation().stop();
            }
            target.setNoGravity(true);
            target.setDeltaMovement(Vec3.ZERO);
        } else {
            STUNS.put(id, new Stun(existing.dim(), Math.max(until, existing.until()), existing.pos(),
                    existing.hadNoAi(), existing.hadNoGravity()));
        }
        if (target instanceof ServerPlayer sp) {
            ServerPlayNetworking.send(sp, new ArcanumPackets.StunPayload((int) (STUNS.get(id).until() - now)));
        }
        if (fresh) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.9F, 0.55F);
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(),
                    14, 0.4, 0.4, 0.4, 0.2);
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
            ServerLevel level = server.getLevel(stun.dim());
            Entity entity = level == null ? null : level.getEntity(entry.getKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                if (entity != null) {
                    restore(entity, stun);
                }
                it.remove();
                continue;
            }
            if (level.getGameTime() >= stun.until()) {
                restore(living, stun);
                it.remove();
                continue;
            }
            living.setDeltaMovement(Vec3.ZERO);
            if (!(living instanceof Player)) {
                living.setPos(stun.pos().x, stun.pos().y, stun.pos().z);
            }
            if (level.getGameTime() % 4 == 0) {
                double angle = level.getGameTime() * 0.5D;
                double y = living.getY() + living.getBbHeight() + 0.25D;
                for (int i = 0; i < 3; i++) {
                    double a = angle + i * (Math.PI * 2.0D / 3.0D);
                    level.sendParticles(ParticleTypes.CRIT, living.getX() + Math.cos(a) * 0.4, y,
                            living.getZ() + Math.sin(a) * 0.4, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    public static void release(Entity entity) {
        Stun stun = STUNS.remove(entity.getUUID());
        if (stun != null) {
            restore(entity, stun);
        }
    }

    private static void restore(Entity entity, Stun stun) {
        if (entity instanceof Mob mob && !stun.hadNoAi()) {
            mob.setNoAi(false);
        }
        if (!stun.hadNoGravity()) {
            entity.setNoGravity(false);
        }
    }
}
