package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.folio.effect.ProjectileBlockers;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SpellguardHandler {
    private SpellguardHandler() {}

    public static final TagKey<EntityType<?>> MAGICAL_PROJECTILES =
        TagKey.create(Registries.ENTITY_TYPE, Arcanum.id("magical_projectiles"));

    private static final int BASE_COOLDOWN_TICKS = 20 * 10;
    private static final int COOLDOWN_STEP_TICKS = 20 * 3;
    private static final int MIN_COOLDOWN_TICKS = 20 * 2;

    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    public static int cooldownTicks(final int level) {
        return Math.max(MIN_COOLDOWN_TICKS, BASE_COOLDOWN_TICKS - COOLDOWN_STEP_TICKS * (Math.max(1, level) - 1));
    }

    public static void register() {
        ProjectileBlockers.registerHit(SpellguardHandler::tryBlock);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> READY_AT.remove(handler.getPlayer().getUUID()));
    }

    public static boolean isReady(final LivingEntity defender) {
        Long readyAt = READY_AT.get(defender.getUUID());
        return readyAt == null || defender.level().getGameTime() >= readyAt;
    }

    private static boolean tryBlock(final Projectile projectile, final HitResult hit) {
        if (!(hit instanceof EntityHitResult entityHit)
            || !(entityHit.getEntity() instanceof LivingEntity defender)
            || !(projectile.level() instanceof ServerLevel level)
            || projectile.isRemoved()
            || !projectile.getType().builtInRegistryHolder().is(MAGICAL_PROJECTILES)) {
            return false;
        }

        ItemStack shield = defender.getItemBlockingWith();
        if (shield == null || shield.isEmpty()) {
            return false;
        }
        int enchantLevel = ArcanumEnchantmentHelper.levelOf(shield, ArcanumEnchantments.SPELLGUARD);
        if (enchantLevel <= 0 || !isReadyAndFrontal(defender, projectile)) {
            return false;
        }

        Entity owner = projectile.getOwner();
        if (owner == defender || (owner instanceof LivingEntity shooter && SpellCombat.isFriendly(defender, shooter))) {
            return false;
        }

        long now = level.getGameTime();
        int cooldown = cooldownTicks(enchantLevel);
        READY_AT.put(defender.getUUID(), now + cooldown);

        Vec3 at = hit.getLocation();
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 10, 0.2D, 0.2D, 0.2D, 0.05D);
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 18, 0.4D, 0.4D, 0.4D, 0.6D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.15D, 0.15D, 0.15D, 0.2D);
        SpellKit.sound(level, at, SoundEvents.SHIELD_BLOCK.value(), 1.0F, 1.5F);
        SpellKit.sound(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.4F);
        SpellKit.sound(level, at, SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 1.7F);
        projectile.discard();

        if (defender instanceof ServerPlayer player) {
            SpellKit.later(cooldown, () -> recharged(player, now + cooldown));
        }
        return true;
    }

    private static boolean isReadyAndFrontal(final LivingEntity defender, final Projectile projectile) {
        if (!isReady(defender)) {
            return false;
        }
        Vec3 toProjectile = new Vec3(projectile.getX() - defender.getX(), 0.0D, projectile.getZ() - defender.getZ());
        if (toProjectile.lengthSqr() < 1.0E-6D) {
            return true;
        }
        Vec3 facing = Vec3.directionFromRotation(0.0F, defender.getYHeadRot());
        return facing.dot(toProjectile.normalize()) > 0.0D;
    }

    private static boolean holdsSpellguard(final ServerPlayer player) {
        return ArcanumEnchantmentHelper.hasEnchantmentOnStack(player.getMainHandItem(), ArcanumEnchantments.SPELLGUARD)
            || ArcanumEnchantmentHelper.hasEnchantmentOnStack(player.getOffhandItem(), ArcanumEnchantments.SPELLGUARD);
    }

    private static void recharged(final ServerPlayer player, final long expectedReadyAt) {
        Long readyAt = READY_AT.get(player.getUUID());
        if (readyAt == null || readyAt != expectedReadyAt || !player.isAlive() || player.isRemoved()
            || !(player.level() instanceof ServerLevel level) || !holdsSpellguard(player)) {
            return;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.9F);
    }
}
