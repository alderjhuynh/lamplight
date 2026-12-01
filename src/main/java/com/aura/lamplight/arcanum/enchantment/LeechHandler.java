package com.aura.lamplight.arcanum.enchantment;

import com.aura.lamplight.mixin.arcanum.ThrownTridentLoyaltyAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LeechHandler {
    private LeechHandler() {}

    static final int LATCH_TICKS_BASE = 100;
    static final int LATCH_TICKS_PER_LEVEL = 40;

    static final int DOT_INTERVAL_TICKS = 10;
    static final float DOT_DAMAGE = 1.0F;

    static final byte HOMING_LOYALTY = 3;
    static final double EMBED_DEPTH = 0.15D;
    static final float IDLE_WOBBLE_DEGREES = 1.2F;
    static final float PULSE_WOBBLE_DEGREES = 7.0F;
    static final double CLIENT_ORIENT_HINT = 0.01D;

    private static final class Latch {
        final int victimId;
        final UUID ownerId;
        final Vec3 localOffset;
        final Vec3 localDir;
        int ticksLeft;
        int age;
        float pulse;

        Latch(int victimId, UUID ownerId, int ticksLeft, Vec3 localOffset, Vec3 localDir) {
            this.victimId = victimId;
            this.ownerId = ownerId;
            this.ticksLeft = ticksLeft;
            this.localOffset = localOffset;
            this.localDir = localDir;
        }
    }

    private static final Map<UUID, Latch> LATCHES = new ConcurrentHashMap<>();

    public static void startLatch(ThrownTrident trident, LivingEntity victim, int level, Vec3 hitLocation, Vec3 impactMotion) {
        if (level <= 0 || !victim.isAlive()) return;
        Entity owner = trident.getOwner();
        if (owner == null || victim == owner) return;
        if (!(trident.level() instanceof ServerLevel)) return;
        int ticks = LATCH_TICKS_BASE + Math.max(0, level - 1) * LATCH_TICKS_PER_LEVEL;

        Vec3 dir = impactMotion != null && impactMotion.lengthSqr() > 1.0E-6D
                ? impactMotion.normalize()
                : fallbackDirection(victim, owner);
        Vec3 embed = clampInside(victim, hitLocation.add(dir.scale(EMBED_DEPTH)));
        float yaw = victim.yBodyRot * Mth.DEG_TO_RAD;
        Latch latch = new Latch(victim.getId(), owner.getUUID(), ticks,
                embed.subtract(victim.position()).yRot(yaw), dir.yRot(yaw));
        LATCHES.put(trident.getUUID(), latch);
        setHoming(trident, false);
        trident.setNoPhysics(true);
        pose(trident, victim, latch);
    }

    private static Vec3 fallbackDirection(LivingEntity victim, Entity owner) {
        Vec3 toVictim = victim.getBoundingBox().getCenter().subtract(owner.getEyePosition());
        return toVictim.lengthSqr() > 1.0E-6D ? toVictim.normalize() : owner.getLookAngle();
    }

    private static Vec3 clampInside(LivingEntity victim, Vec3 p) {
        AABB box = victim.getBoundingBox();
        double inset = Math.min(0.1D, Math.min(box.getXsize(), box.getYsize()) * 0.25D);
        AABB inner = box.inflate(-inset);
        return new Vec3(Mth.clamp(p.x, inner.minX, inner.maxX), Mth.clamp(p.y, inner.minY, inner.maxY),
                Mth.clamp(p.z, inner.minZ, inner.maxZ));
    }

    private static void pose(ThrownTrident trident, LivingEntity victim, Latch latch) {
        float bodyYaw = victim.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 pos = victim.position().add(latch.localOffset.yRot(-bodyYaw));
        Vec3 dir = latch.localDir.yRot(-bodyYaw);

        double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) (Mth.atan2(dir.x, dir.z) * 180.0D / Math.PI);
        float pitch = (float) (Mth.atan2(dir.y, horizontal) * 180.0D / Math.PI);

        float amp = IDLE_WOBBLE_DEGREES + PULSE_WOBBLE_DEGREES * latch.pulse;
        yaw += Mth.sin(latch.age * 1.7F) * amp;
        pitch = Mth.clamp(pitch + Mth.cos(latch.age * 2.3F) * amp * 0.6F, -89.0F, 89.0F);
        latch.pulse *= 0.82F;

        float yawRad = yaw * Mth.DEG_TO_RAD;
        float pitchRad = pitch * Mth.DEG_TO_RAD;
        float cosPitch = Mth.cos(pitchRad);
        Vec3 hint = new Vec3(-Mth.sin(yawRad) * cosPitch, Mth.sin(pitchRad), -Mth.cos(yawRad) * cosPitch)
                .scale(CLIENT_ORIENT_HINT);

        trident.setPos(pos);
        trident.setDeltaMovement(hint);
        trident.setYRot(yaw);
        trident.setXRot(pitch);
        trident.yRotO = yaw;
        trident.xRotO = pitch;
        trident.needsSync = true;
    }

    public static void tickLatch(ThrownTrident trident) {
        if (!(trident.level() instanceof ServerLevel server)) return;
        Latch latch = LATCHES.get(trident.getUUID());
        if (latch == null) return;

        LivingEntity victim = findVictim(server, latch);
        Player owner = server.getServer().getPlayerList().getPlayer(latch.ownerId);
        if (victim == null || victim.isRemoved() || !victim.isAlive()
                || owner == null || owner.isRemoved() || !owner.isAlive()) {
            releaseLatch(trident);
            return;
        }

        latch.age++;
        if (latch.ticksLeft % DOT_INTERVAL_TICKS == 0) latch.pulse = 1.0F;
        pose(trident, victim, latch);

        if (latch.ticksLeft % DOT_INTERVAL_TICKS == 0) {
            DamageSource source = server.damageSources().indirectMagic(trident, owner);
            if (victim.hurtServer(server, source, DOT_DAMAGE) && victim.isAlive()) {
                owner.heal(DOT_DAMAGE);
            }
        }

        if (--latch.ticksLeft <= 0) {
            releaseLatch(trident);
        }
    }

    public static boolean isLatched(Entity trident) {
        return LATCHES.containsKey(trident.getUUID());
    }

    private static void releaseLatch(ThrownTrident trident) {
        LATCHES.remove(trident.getUUID());
        setHoming(trident, true);
    }

    private static void setHoming(ThrownTrident trident, boolean enabled) {
        trident.getEntityData().set(ThrownTridentLoyaltyAccessor.lamplight$loyaltyData(), enabled ? HOMING_LOYALTY : (byte) 0);
    }

    private static LivingEntity findVictim(ServerLevel server, Latch latch) {
        Entity entity = server.getEntity(latch.victimId);
        return entity instanceof LivingEntity living ? living : null;
    }
}
