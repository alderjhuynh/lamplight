package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ArmorEffects {

    private static final Identifier PILGRIM_SPEED = Arcanum.id("pilgrim_speed");
    private static final Identifier PILGRIM_EFFICIENCY = Arcanum.id("pilgrim_efficiency");
    private static final double SOUL_SPEED_III = 0.0615D;

    private static final int RING_TICKS = 12;
    private static final double RING_RADIUS = 5.0D;
    private static final int RING_INTERVAL = 80;

    private static final Map<UUID, Float> REGEN = new HashMap<>();
    private static final Set<UUID> LAST_STAND = new HashSet<>();
    private static final Set<UUID> WALL_KICK_USED = new HashSet<>();

    private static final class Ring {
        final UUID owner;
        final ServerLevel level;
        int age;
        final Set<UUID> hit = new HashSet<>();

        Ring(UUID owner, ServerLevel level) {
            this.owner = owner;
            this.level = level;
        }
    }

    private static final List<Ring> RINGS = new ArrayList<>();

    private ArmorEffects() {
    }

    public static void clearPlayer(UUID id) {
        REGEN.remove(id);
        LAST_STAND.remove(id);
        WALL_KICK_USED.remove(id);
        RINGS.removeIf(r -> r.owner.equals(id));
    }

    public static void ensure(LivingEntity entity, Holder<MobEffect> effect, int duration, int refreshBelow, boolean visible) {
        MobEffectInstance current = entity.getEffect(effect);
        if (current == null || current.getDuration() < refreshBelow || current.getAmplifier() != 0) {
            entity.addEffect(new MobEffectInstance(effect, duration, 0, true, visible, visible));
        }
    }

    public static void nightVision(LivingEntity entity) {
        ensure(entity, MobEffects.NIGHT_VISION, 600, 400, false);
    }

    public static void tick(ServerLevel level, ServerPlayer player) {
        regeneration(player);
        hunger(player);
        provisioner(player);
        lastStand(level, player);
        pilgrim(player);
        wallKick(level, player);
        shroud(level, player);
    }

    private static void regeneration(ServerPlayer player) {
        UUID id = player.getUUID();
        double rate = 0.0D;
        if (RebuildHandler.armorLvl(player, ArcanumEnchantments.DRAGONHEART) > 0) {
            rate = Math.max(rate, 1.0D / 50.0D);
        }
        int regrowth = RebuildHandler.armorLvl(player, ArcanumEnchantments.REGROWTH);
        if (regrowth > 0) {
            rate = Math.max(rate, 1.0D / (50 >> Math.min(regrowth - 1, 4)));
        }
        if (RebuildHandler.armorLvl(player, ArcanumEnchantments.GROVEKEEPER) > 0) {
            rate = Math.max(rate, 1.0D / 50.0D);
        }
        if (rate <= 0.0D || !player.isAlive() || player.getHealth() >= player.getMaxHealth()) {
            REGEN.remove(id);
            return;
        }
        float acc = REGEN.getOrDefault(id, 0.0F) + (float) rate;
        if (acc >= 1.0F) {
            player.heal(1.0F);
            acc -= 1.0F;
        }
        REGEN.put(id, acc);
    }

    private static void hunger(ServerPlayer player) {
        if (RebuildHandler.armorLvl(player, ArcanumEnchantments.GROVEKEEPER) > 0
                && player.tickCount % 160 == 0 && player.getFoodData().needsFood()) {
            player.getFoodData().eat(1, 0.0F);
        }
    }

    private static void provisioner(ServerPlayer player) {
        if (RebuildHandler.armorLvl(player, ArcanumEnchantments.PROVISIONER) <= 0) {
            return;
        }
        ensure(player, MobEffects.WATER_BREATHING, 200, 100, false);
        nightVision(player);
        if (player.tickCount % 120 == 0 && player.getFoodData().needsFood()) {
            player.getFoodData().eat(1, 0.0F);
        }
    }

    public static boolean lastStandActive(LivingEntity entity) {
        return RebuildHandler.armorLvl(entity, ArcanumEnchantments.LAST_STAND) > 0
                && entity.getHealth() < entity.getMaxHealth() * 0.4F;
    }

    private static void lastStand(ServerLevel level, ServerPlayer player) {
        UUID id = player.getUUID();
        boolean active = player.isAlive() && lastStandActive(player);
        boolean was = LAST_STAND.contains(id);
        if (active && !was) {
            LAST_STAND.add(id);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.6F);
            level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY(0.5), player.getZ(),
                    24, 0.5, 0.7, 0.5, 0.3);
        } else if (!active && was) {
            LAST_STAND.remove(id);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5F, 1.4F);
        }
        if (active) {
            if (player.tickCount % 24 == 0) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.8F, 1.0F);
            }
            if (player.tickCount % 4 == 0) {
                level.sendParticles(new DustParticleOptions(0xC01818, 1.2F),
                        player.getX(), player.getY(0.55), player.getZ(), 2, 0.35, 0.6, 0.35, 0.0);
            }
        }
    }

    private static void pilgrim(ServerPlayer player) {
        boolean on = RebuildHandler.armorLvl(player, ArcanumEnchantments.PILGRIM) > 0
                && player.onGround() && onPath(player);
        setModifier(player, Attributes.MOVEMENT_SPEED, PILGRIM_SPEED, SOUL_SPEED_III, on);
        setModifier(player, Attributes.MOVEMENT_EFFICIENCY, PILGRIM_EFFICIENCY, 1.0D, on);
    }

    private static boolean onPath(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos feet = player.blockPosition();
        return level.getBlockState(feet).is(Blocks.DIRT_PATH)
                || level.getBlockState(feet.below()).is(Blocks.DIRT_PATH)
                || level.getBlockState(player.getOnPos()).is(Blocks.DIRT_PATH);
    }

    private static void setModifier(ServerPlayer player, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                    Identifier id, double amount, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        boolean has = instance.getModifier(id) != null;
        if (on && !has) {
            instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        } else if (!on && has) {
            instance.removeModifier(id);
        }
    }

    private static void wallKick(ServerLevel level, ServerPlayer player) {
        UUID id = player.getUUID();
        if (player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger()
                || player.getAbilities().flying || player.isFallFlying()) {
            WALL_KICK_USED.remove(id);
            return;
        }
        if (!player.isShiftKeyDown() || WALL_KICK_USED.contains(id)
                || RebuildHandler.armorLvl(player, ArcanumEnchantments.WALL_KICK) <= 0) {
            return;
        }
        Direction wall = null;
        AABB box = player.getBoundingBox();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            AABB probe = box.move(dir.getStepX() * 0.14D, 0.0D, dir.getStepZ() * 0.14D);
            if (!level.noCollision(player, probe)) {
                wall = dir;
                break;
            }
        }
        if (wall == null) {
            return;
        }
        WALL_KICK_USED.add(id);
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x - wall.getStepX() * 0.22D, 0.55D, v.z - wall.getStepZ() * 0.22D);
        player.hurtMarked = true;
        player.fallDistance = 0.0D;
        level.sendParticles(ParticleTypes.POOF, player.getX() + wall.getStepX() * 0.4, player.getY(0.4),
                player.getZ() + wall.getStepZ() * 0.4, 6, 0.15, 0.2, 0.15, 0.02);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.7F, 1.5F);
    }

    private static void shroud(ServerLevel level, ServerPlayer player) {
        if (player.isAlive() && player.tickCount % RING_INTERVAL == 0
                && RebuildHandler.armorLvl(player, ArcanumEnchantments.SHROUD) > 0) {
            RINGS.add(new Ring(player.getUUID(), level));
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.5F, 0.6F);
        }
    }

    public static void tickGlobal(MinecraftServer server) {
        if (RINGS.isEmpty()) {
            return;
        }
        Iterator<Ring> it = RINGS.iterator();
        while (it.hasNext()) {
            Ring ring = it.next();
            if (!(ring.level.getEntity(ring.owner) instanceof ServerPlayer owner) || !owner.isAlive()
                    || owner.level() != ring.level || ring.age > RING_TICKS) {
                it.remove();
                continue;
            }
            ring.age++;
            double radius = RING_RADIUS * ring.age / RING_TICKS;
            double cx = owner.getX();
            double cy = owner.getY() + 0.15D;
            double cz = owner.getZ();
            int points = Math.max(18, (int) (radius * 10));
            for (int i = 0; i < points; i++) {
                double a = i * (Math.PI * 2.0D / points);
                double px = cx + Math.cos(a) * radius;
                double pz = cz + Math.sin(a) * radius;
                ring.level.sendParticles(new DustParticleOptions(0x180A24, 1.8F), px, cy, pz, 1, 0.0, 0.05, 0.0, 0.0);
                if (i % 3 == 0) {
                    ring.level.sendParticles(ParticleTypes.SQUID_INK, px, cy + 0.2, pz, 0, 0.0, 0.02, 0.0, 1.0);
                }
            }
            AABB area = new AABB(cx - radius, cy - 1.0, cz - radius, cx + radius, cy + 3.0, cz + radius);
            for (LivingEntity target : ring.level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (target == owner || !target.isAlive() || ring.hit.contains(target.getUUID())
                        || target.isAlliedTo(owner)) {
                    continue;
                }
                double dx = target.getX() - cx;
                double dz = target.getZ() - cz;
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                ring.hit.add(target.getUUID());
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, true, true), owner);
            }
        }
    }
}
