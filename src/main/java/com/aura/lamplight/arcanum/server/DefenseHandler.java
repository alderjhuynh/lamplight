package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.folio.effect.SpellMagicSource;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.combat.DamageModifiers;
import com.aura.lamplight.journeyman.gear.ArmorClass;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.stats.StatSheet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;

public final class DefenseHandler {
    private DefenseHandler() {}

    private static final float SHIELD_SPELL_MULTIPLIER = 0.5F;
    private static final float GRACE_CAP = 0.70F;
    private static final int GRACE_WINDOW_TICKS = 10;
    private static final int GRACE_COOLDOWN_TICKS = 20 * 60;
    private static final float JUGGERNAUT_THRESHOLD = 0.40F;
    private static final float SPELLWEAVE_SHARE = 0.30F;
    private static final float SPELLWEAVE_MANA_PER_DAMAGE = 2.0F;
    private static final int SLIPSTREAM_TICKS = 20;
    private static final float SLIPSTREAM_MULTIPLIER = 0.70F;
    private static final double STANDOFF_RANGE = 10.0D;
    private static final float STANDOFF_MULTIPLIER = 0.75F;

    private static final class Window {
        long start;
        float taken;
        boolean graced;
    }

    private static final Map<UUID, Map<UUID, Window>> WINDOWS = new HashMap<>();
    private static final Map<UUID, Long> GRACE_READY = new HashMap<>();
    private static final Map<UUID, Long> SLIPSTREAM_UNTIL = new HashMap<>();

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            WINDOWS.remove(id);
            GRACE_READY.remove(id);
            SLIPSTREAM_UNTIL.remove(id);
        });
    }

    public static void onMobility(final ServerPlayer player) {
        SLIPSTREAM_UNTIL.put(player.getUUID(), player.level().getGameTime() + SLIPSTREAM_TICKS);
    }

    public static float apply(final ServerPlayer player, final DamageSource source, float damage) {
        if (damage <= 0.0F || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || isSentence(source)) {
            return damage;
        }
        long now = player.level().getGameTime();
        Entity attacker = source.getEntity();
        boolean spell = isSpell(source);

        if (spell && shieldFaces(player, source)) {
            damage *= SHIELD_SPELL_MULTIPLIER;
        }
        if ((spell || source.getDirectEntity() instanceof Projectile)
                && now < SLIPSTREAM_UNTIL.getOrDefault(player.getUUID(), 0L)
                && wears(player, ArcanumEnchantments.SLIPSTREAM)) {
            damage *= SLIPSTREAM_MULTIPLIER;
        }
        if (attacker != null && attacker != player && player.distanceTo(attacker) > STANDOFF_RANGE
                && wears(player, ArcanumEnchantments.STANDOFF)) {
            damage *= STANDOFF_MULTIPLIER;
        }
        if (wears(player, ArcanumEnchantments.JUGGERNAUT) && StatSheet.armorClass(player) == ArmorClass.HEAVY) {
            float threshold = player.getMaxHealth() * JUGGERNAUT_THRESHOLD;
            if (damage > threshold) {
                damage = threshold + (damage - threshold) * 0.5F;
            }
        }
        if (wears(player, ArcanumEnchantments.SPELLWEAVE)
                && Skills.attributePoints(player, Attr.INTELLIGENCE) >= JourneymanConfig.get().spellweaveIntThreshold) {
            double drained = FolioManaHandler.drain(player, damage * SPELLWEAVE_SHARE * SPELLWEAVE_MANA_PER_DAMAGE);
            damage -= (float) (drained / SPELLWEAVE_MANA_PER_DAMAGE);
        }
        if (attacker != null && attacker != player) {
            damage = savingGrace(player, attacker.getUUID(), damage, now);
        }
        return DamageModifiers.secondWind(player, source, damage);
    }

    private static float savingGrace(final ServerPlayer player, final UUID attacker, final float damage, final long now) {
        Map<UUID, Window> windows = WINDOWS.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        windows.values().removeIf(old -> now - old.start >= GRACE_WINDOW_TICKS || now < old.start);
        Window window = windows.computeIfAbsent(attacker, id -> {
            Window fresh = new Window();
            fresh.start = now;
            return fresh;
        });
        float cap = player.getMaxHealth() * GRACE_CAP;
        if (!window.graced && window.taken + damage > cap && now >= GRACE_READY.getOrDefault(player.getUUID(), 0L)) {
            window.graced = true;
            GRACE_READY.put(player.getUUID(), now + GRACE_COOLDOWN_TICKS);
            announce(player);
        }
        float allowed = window.graced ? Math.min(damage, Math.max(0.0F, cap - window.taken)) : damage;
        window.taken += allowed;
        return allowed;
    }

    private static void announce(final ServerPlayer player) {
        player.sendOverlayMessage(Component.translatable("lamplight.saving_grace"));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.6F);
        ((net.minecraft.server.level.ServerLevel) player.level()).sendParticles(ParticleTypes.END_ROD,
            player.getX(), player.getY(0.5D), player.getZ(), 20, 0.4D, 0.6D, 0.4D, 0.05D);
    }

    private static boolean wears(final ServerPlayer player, final ResourceKey<Enchantment> key) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (ArcanumEnchantmentHelper.hasEnchantmentOnStack(player.getItemBySlot(slot), key)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSentence(final DamageSource source) {
        return source.typeHolder().unwrapKey().map(k -> k.identifier().equals(
            Identifier.fromNamespaceAndPath("lamplight", "borrowed_time"))).orElse(false);
    }

    private static boolean isSpell(final DamageSource source) {
        if (source instanceof SpellMagicSource) {
            return true;
        }
        return source.typeHolder().unwrapKey().map(k -> {
            Identifier id = k.identifier();
            String path = id.getPath();
            return id.getNamespace().equals("lamplight") && path.startsWith("folio_")
                && !path.equals("folio_burn") && !path.equals("folio_bleed");
        }).orElse(false);
    }

    private static boolean shieldFaces(final ServerPlayer player, final DamageSource source) {
        var shield = player.getItemBlockingWith();
        Entity from = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (shield == null || shield.isEmpty() || from == null || from == player) {
            return false;
        }
        Vec3 toward = new Vec3(from.getX() - player.getX(), 0.0D, from.getZ() - player.getZ());
        return toward.lengthSqr() < 1.0E-6D
            || Vec3.directionFromRotation(0.0F, player.getYHeadRot()).dot(toward.normalize()) > 0.0D;
    }
}
