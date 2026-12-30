package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ArmorEffects {

    private static final Identifier PILGRIM_SPEED = Arcanum.id("pilgrim_speed");
    private static final Identifier PILGRIM_EFFICIENCY = Arcanum.id("pilgrim_efficiency");
    private static final double SOUL_SPEED_III = 0.0615D;

    private static final double SHROUD_RING_RADIUS = 1.0D;
    private static final double SHROUD_AURA_RADIUS = 5.0D;
    private static final int SHROUD_AURA_INTERVAL = 80;

    private static final Map<UUID, Float> REGEN = new HashMap<>();
    private static final Set<UUID> LAST_STAND = new HashSet<>();

    private ArmorEffects() {
    }

    public static void clearPlayer(UUID id) {
        REGEN.remove(id);
        LAST_STAND.remove(id);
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
        if (player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger()
                || player.getAbilities().flying || player.isFallFlying()) {
            return;
        }
        if (!player.isShiftKeyDown()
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
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x - wall.getStepX() * 0.06D, 0.7D, v.z - wall.getStepZ() * 0.06D);
        player.hurtMarked = true;
        player.fallDistance = 0.0D;
        com.aura.lamplight.puppeteer.MovementPoseState.wallKicked(player);
        if (player.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.POOF, player.getX() + wall.getStepX() * 0.4, player.getY(0.4),
                    player.getZ() + wall.getStepZ() * 0.4, 6, 0.15, 0.2, 0.15, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.7F, 1.5F);
        }
    }

    private static void shroud(ServerLevel level, ServerPlayer player) {
        if (!player.isAlive() || RebuildHandler.armorLvl(player, ArcanumEnchantments.SHROUD) <= 0) {
            return;
        }
        if (player.tickCount % 10 == 0) {
            shroudRing(level, player);
        }
        if (player.tickCount % SHROUD_AURA_INTERVAL == 0) {
            shroudAura(level, player);
        }
    }

    private static void shroudRing(ServerLevel level, ServerPlayer player) {
        double cx = player.getX();
        double cy = player.getY() + 0.15D;
        double cz = player.getZ();
        int points = 8;
        for (int i = 0; i < points; i++) {
            double a = i * (Math.PI * 2.0D / points);
            double px = cx + Math.cos(a) * SHROUD_RING_RADIUS;
            double pz = cz + Math.sin(a) * SHROUD_RING_RADIUS;
            level.sendParticles(new DustParticleOptions(0x180A24, 1.8F), px, cy, pz, 1, 0.0, 0.05, 0.0, 0.0);
        }
    }

    private static void shroudAura(ServerLevel level, ServerPlayer player) {
        double cx = player.getX();
        double cy = player.getY() + 0.15D;
        double cz = player.getZ();
        AABB area = new AABB(cx - SHROUD_AURA_RADIUS, cy - 1.0D, cz - SHROUD_AURA_RADIUS,
                cx + SHROUD_AURA_RADIUS, cy + 3.0D, cz + SHROUD_AURA_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive() || target.isAlliedTo(player)) {
                continue;
            }
            double dx = target.getX() - cx;
            double dz = target.getZ() - cz;
            if (dx * dx + dz * dz > SHROUD_AURA_RADIUS * SHROUD_AURA_RADIUS) {
                continue;
            }
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, true, true), player);
        }
    }
}
