package com.aura.lamplight.folio.server;

import com.aura.lamplight.armory.ThrownChakram;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.effect.FolioEffectTags;
import com.aura.lamplight.folio.effect.FolioEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

public final class Corruption {
    private Corruption() {}

    public static final int DURATION_TICKS = 20 * 60 * 10;
    public static final double CAPACITY_PER_MAX_MANA = 2.0D;
    public static final double COOLDOWN_REDUCTION_PER_OMEN_LEVEL = 0.15D;

    private static final double BACKLASH_PER_POINT = 0.6D;
    private static final float BACKLASH_MINIMUM = 4.0F;
    private static final int BACKLASH_INTERVAL_TICKS = 10;

    private static final double DRAIN_PER_WEAPON_DAMAGE = 1.5D;

    private static final float COLLAPSE_MAX_HEALTH_SHARE = 0.9F;
    public static final int BURNOUT_TICKS = 20 * 60;

    private static final TagKey<Item> MELEE_WEAPONS =
        TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("melee_weapons/master"));

    private static final class State {
        static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("capacity").forGetter(s -> s.capacity),
            Codec.DOUBLE.fieldOf("points").forGetter(s -> s.points),
            Codec.DOUBLE.fieldOf("overflow").forGetter(s -> s.overflow),
            Codec.INT.fieldOf("remaining").forGetter(s -> s.remaining),
            Codec.INT.fieldOf("omen_level").forGetter(s -> s.omenLevel),
            Codec.DOUBLE.fieldOf("stored_mana").forGetter(s -> s.storedMana)
        ).apply(instance, State::new));

        final double capacity;
        double points;
        /** Points spent past capacity that have not been paid for in health yet. */
        double overflow;
        int remaining;
        final int omenLevel;
        final double storedMana;
        int backlashDelay;

        State(final double capacity, final double points, final double overflow, final int remaining,
              final int omenLevel, final double storedMana) {
            this.capacity = capacity;
            this.points = points;
            this.overflow = overflow;
            this.remaining = remaining;
            this.omenLevel = omenLevel;
            this.storedMana = storedMana;
        }
    }

    public record View(double points, double capacity, int remainingTicks) {}

    private static final AttachmentType<State> STATE = AttachmentRegistry.<State>builder()
        .persistent(State.CODEC)
        .buildAndRegister(Folio.id("corruption"));

    /** Synced to the owner: client code such as the target lock asks whether a spell is affordable. */
    private static final AttachmentType<Boolean> CORRUPTED = AttachmentRegistry.<Boolean>builder()
        .persistent(Codec.BOOL)
        .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly())
        .buildAndRegister(Folio.id("corrupted"));

    private static final AttachmentType<Integer> BURNOUT = AttachmentRegistry.<Integer>builder()
        .persistent(Codec.INT)
        .buildAndRegister(Folio.id("corruption_burnout"));

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(Corruption::tick);
        DamageEffectHooks.registerHealthLoss(Corruption::onHealthLost);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                player.removeAttached(STATE);
                player.removeAttached(CORRUPTED);
                player.removeAttached(BURNOUT);
            }
        });
    }

    public static boolean active(final Player player) {
        return Boolean.TRUE.equals(player.getAttached(CORRUPTED));
    }

    public static @Nullable View view(final Player player) {
        State state = player.getAttached(STATE);
        return state == null ? null : new View(state.points, state.capacity, state.remaining);
    }

    public static double cooldownScale(final Player player) {
        State state = player.getAttached(STATE);
        return state == null ? 1.0D : 1.0D - COOLDOWN_REDUCTION_PER_OMEN_LEVEL * state.omenLevel;
    }

    public static void begin(final ServerPlayer player, final int omenLevel) {
        double capacity = FolioManaHandler.maxMana(player) * CAPACITY_PER_MAX_MANA;
        double storedMana = FolioManaHandler.mana(player);
        FolioManaHandler.drain(player, storedMana);
        player.setAttached(STATE, new State(capacity, 0.0D, 0.0D, DURATION_TICKS, omenLevel, storedMana));
        player.setAttached(CORRUPTED, Boolean.TRUE);
    }

    static void add(final Player player, final double amount) {
        State state = player.getAttached(STATE);
        if (state == null || amount <= 0.0D) {
            return;
        }
        double added = Math.min(amount, Math.max(0.0D, state.capacity - state.points));
        state.points += added;
        state.overflow += amount - added;
    }

    static void refund(final Player player, final double amount) {
        State state = player.getAttached(STATE);
        if (state == null || amount <= 0.0D) {
            return;
        }
        double fromOverflow = Math.min(amount, state.overflow);
        state.overflow -= fromOverflow;
        state.points = Math.max(0.0D, state.points - (amount - fromOverflow));
    }

    public static boolean isSelfDamage(final DamageSource source) {
        return source.is(FolioDamageTypes.CORRUPTION_BACKLASH) || source.is(FolioDamageTypes.CORRUPTION_COLLAPSE);
    }

    private static void onHealthLost(final ServerLevel level, final LivingEntity target, final DamageSource source,
                                     final float lost) {
        if (!(source.getEntity() instanceof ServerPlayer attacker) || attacker == target || target instanceof ArmorStand) {
            return;
        }
        State state = attacker.getAttached(STATE);
        if (state != null && isWeaponHit(attacker, source)) {
            state.points = Math.max(0.0D, state.points - lost * DRAIN_PER_WEAPON_DAMAGE);
        }
    }

    private static boolean isWeaponHit(final ServerPlayer attacker, final DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof AbstractArrow || direct instanceof ThrownChakram) {
            return true;
        }
        return direct == attacker && source.is(FolioEffectTags.MELEE) && attacker.getWeaponItem().is(MELEE_WEAPONS);
    }

    private static void tick(final MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) {
                continue;
            }
            State state = player.getAttached(STATE);
            if (state != null) {
                tickState(player, state);
            }
            Integer burnout = player.getAttached(BURNOUT);
            if (burnout != null && player.isAlive()) {
                tickBurnout(player, burnout);
            }
        }
    }

    private static void tickState(final ServerPlayer player, final State state) {
        if (state.remaining > 0) {
            state.remaining--;
        }
        if (state.backlashDelay > 0) {
            state.backlashDelay--;
        }
        boolean expired = state.remaining <= 0;

        if (state.overflow > 0.0D && (expired || state.backlashDelay <= 0 && !FolioCastHandler.isWindingUp(player))) {
            float damage = Math.max(BACKLASH_MINIMUM, (float) (state.overflow * BACKLASH_PER_POINT));
            if (selfDamage(player, FolioDamageTypes.CORRUPTION_BACKLASH, damage)) {
                state.overflow = 0.0D;
                state.backlashDelay = BACKLASH_INTERVAL_TICKS;
                sound(player, SoundEvents.WARDEN_ATTACK_IMPACT, 1.0F, 0.8F);
            }
        }

        if (expired && player.isAlive()) {
            collapse(player, state);
        }
    }

    private static void collapse(final ServerPlayer player, final State state) {
        float share = state.capacity <= 0.0D ? 0.0F : (float) (state.points / state.capacity);
        float damage = share * COLLAPSE_MAX_HEALTH_SHARE * player.getMaxHealth();
        if (damage > 0.0F && !selfDamage(player, FolioDamageTypes.CORRUPTION_COLLAPSE, damage)) {
            return;
        }
        if (!player.isAlive()) {
            return;
        }
        player.removeAttached(STATE);
        player.removeAttached(CORRUPTED);
        FolioManaHandler.restore(player, state.storedMana);
        player.setAttached(BURNOUT, BURNOUT_TICKS);
        sound(player, SoundEvents.BEACON_DEACTIVATE, 1.0F, 0.6F);
    }

    private static boolean selfDamage(final ServerPlayer player,
                                      final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> type,
                                      final float amount) {
        if (player.getAbilities().invulnerable || player.isSpectator()) {
            return true;
        }
        ServerLevel level = player.level();
        return player.hurtServer(level, level.damageSources().source(type), amount);
    }

    private static void tickBurnout(final ServerPlayer player, final int remaining) {
        if (remaining <= 0) {
            player.removeAttached(BURNOUT);
            player.removeEffect(FolioEffects.MANA_BURNOUT);
            return;
        }
        if (!player.hasEffect(FolioEffects.MANA_BURNOUT)) {
            player.addEffect(new MobEffectInstance(FolioEffects.MANA_BURNOUT, remaining, 0, false, false, true));
        }
        player.setAttached(BURNOUT, remaining - 1);
    }

    private static void sound(final ServerPlayer player, final net.minecraft.sounds.SoundEvent sound,
                              final float volume, final float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
