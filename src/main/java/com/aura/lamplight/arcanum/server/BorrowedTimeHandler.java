package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class BorrowedTimeHandler {
    private BorrowedTimeHandler() {}

    public static final int COOLDOWN_TICKS = 5 * 60 * 20;
    public static final int DEADLINE_TICKS = 30 * 20;

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static final ResourceKey<DamageType> SENTENCE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Arcanum.id("borrowed_time"));

    private static final AttachmentType<Long> COOLDOWN_END = AttachmentRegistry.<Long>builder()
            .persistent(Codec.LONG)
            .copyOnDeath()
            .buildAndRegister(Arcanum.id("borrowed_time_cooldown_end"));

    private static final AttachmentType<Long> DOOM_END = AttachmentRegistry.<Long>builder()
            .persistent(Codec.LONG)
            .buildAndRegister(Arcanum.id("borrowed_time_doom_end"));

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(BorrowedTimeHandler::tick);
    }

    public static boolean tryCheatDeath(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (isDoomed(player)) {
            return false;
        }
        List<ItemStack> carriers = carriers(player);
        if (carriers.isEmpty()) {
            return false;
        }
        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();
        if (get(player, COOLDOWN_END) > now) {
            return false;
        }

        player.setAttached(COOLDOWN_END, now + COOLDOWN_TICKS);
        player.setAttached(DOOM_END, now + DEADLINE_TICKS);
        for (ItemStack stack : carriers) {
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        }

        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.setAirSupply(player.getMaxAirSupply());
        com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id("borrowed_time"));

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY(1.0D), player.getZ(),
                40, 0.4D, 0.8D, 0.4D, 0.05D);
        return true;
    }

    public static void onKill(ServerLevel level, LivingEntity victim, DamageSource source) {
        if (source.is(SENTENCE)) {
            return;
        }
        ServerPlayer killer = null;
        if (source.getEntity() instanceof ServerPlayer direct) {
            killer = direct;
        } else if (victim.getKillCredit() instanceof ServerPlayer credited) {
            killer = credited;
        }
        if (killer == null || killer == victim || !isDoomed(killer)) {
            return;
        }
        killer.setAttached(DOOM_END, 0L);
        level.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, killer.getX(), killer.getY(1.0D), killer.getZ(),
                30, 0.4D, 0.8D, 0.4D, 0.3D);
        killer.sendSystemMessage(Component.translatable("lamplight.borrowed_time.pardoned")
                .withStyle(ChatFormatting.GREEN), true);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) {
                continue;
            }
            ServerLevel level = (ServerLevel) player.level();
            long now = level.getGameTime();

            long doomEnd = get(player, DOOM_END);
            if (doomEnd > 0L) {
                long remaining = doomEnd - now;
                if (remaining <= 0L) {
                    execute(level, player);
                    continue;
                }
                doomedTick(level, player, remaining);
            }

            if (player.tickCount % 20 == 0) {
                restoreCooldownOverlay(player, now);
            }
        }
    }

    private static void doomedTick(ServerLevel level, ServerPlayer player, long remaining) {
        if (player.tickCount % 20 != 0) {
            return;
        }
        int seconds = (int) Math.ceil(remaining / 20.0D);
        boolean urgent = seconds <= 10;
        player.sendSystemMessage(Component.translatable("lamplight.borrowed_time.countdown", seconds)
                .withStyle(urgent ? ChatFormatting.RED : ChatFormatting.DARK_PURPLE), true);
        if (urgent) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY(1.0D), player.getZ(),
                3, 0.3D, 0.6D, 0.3D, 0.01D);
    }

    private static void restoreCooldownOverlay(ServerPlayer player, long now) {
        long end = get(player, COOLDOWN_END);
        if (end <= now) {
            return;
        }
        int remaining = (int) Math.min(end - now, COOLDOWN_TICKS);
        for (ItemStack stack : carriers(player)) {
            if (!player.getCooldowns().isOnCooldown(stack)) {
                player.getCooldowns().addCooldown(stack, remaining);
            }
        }
    }

    private static void execute(ServerLevel level, ServerPlayer player) {
        player.setAttached(DOOM_END, 0L);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.0F, 0.8F);

        DamageSource sentence = new DamageSource(
                level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(SENTENCE));
        player.hurtServer(level, sentence, Float.MAX_VALUE);

        if (!player.isDeadOrDying()) {
            player.getCombatTracker().recordDamage(sentence, Float.MAX_VALUE);
            player.setHealth(0.0F);
            player.die(sentence);
        }
    }

    private static boolean isDoomed(ServerPlayer player) {
        return get(player, DOOM_END) > 0L;
    }

    private static long get(ServerPlayer player, AttachmentType<Long> type) {
        Long value = player.getAttached(type);
        return value == null ? 0L : value;
    }

    private static List<ItemStack> carriers(ServerPlayer player) {
        List<ItemStack> out = new ArrayList<>(1);
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (RebuildHandler.lvl(stack, ArcanumEnchantments.BORROWED_TIME) > 0) {
                out.add(stack);
            }
        }
        return out;
    }
}
