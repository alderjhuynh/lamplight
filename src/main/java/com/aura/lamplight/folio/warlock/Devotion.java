package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.entity.BloodThrallEntity;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.server.SpellbookBonuses;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.journeyman.xp.MobOrigin;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class Devotion {
    private Devotion() {}

    private static final Set<String> UTILITY = Set.of(
        "teleport", "shield", "hex_mark", "echo_edge", "bloodhound", "bloodveil", "phasewalk",
        "astral_projection", "waymark", "nullify", "recall", "skystep", "tailwind", "windborne",
        "slipstream", "counter_stance", "static_field", "binding", "bloodbound_thrall", "marionette",
        "tether", "benediction", "reprieve", "absolution", "censure", "corruption_catalyst",
        "crimson_step");

    private static final double TENET_BONUS = WarlockRules.TENET_MULTIPLIER - 1.0D;
    private static final int CLUSTER_TICKS = 10;
    private static final int FOLLOW_UP_TICKS = 100;
    private static final int PAID_TICKS = 100;
    private static final int FIGHT_MEMORY_TICKS = 60 * 20;

    private static final class Fight {
        double earned;
        long tick;
    }

    private static final class Progress {
        final Map<UUID, Fight> fights = new HashMap<>();
        final Set<UUID> cluster = new HashSet<>();
        long clusterTick = Long.MIN_VALUE / 2;
        double clusterUnpaid;
        long arcaneTick = Long.MIN_VALUE / 2;
        double arcaneEarned;
        long paidTick = Long.MIN_VALUE / 2;
    }

    private record Poisoner(UUID player, long until) {}

    private static final Map<UUID, Progress> PROGRESS = new HashMap<>();
    private static final Map<UUID, Poisoner> POISONERS = new HashMap<>();
    private static final Map<Entity, SpellSchool> SPELL_PROJECTILES = new WeakHashMap<>();
    private static @Nullable SpellSchool weaponSchool;

    public static void asSpell(final SpellSchool school, final Runnable body) {
        SpellSchool previous = weaponSchool;
        weaponSchool = school;
        try {
            body.run();
        } finally {
            weaponSchool = previous;
        }
    }

    public static void tagProjectile(final Entity projectile, final SpellSchool school) {
        SPELL_PROJECTILES.put(projectile, school);
    }

    public static void poisoned(final LivingEntity target, final LivingEntity caster, final int duration) {
        if (caster instanceof ServerPlayer player && Warlocks.follows(player, SpellSchool.NATURE)) {
            POISONERS.put(target.getUUID(), new Poisoner(player.getUUID(), target.level().getGameTime() + duration));
        }
    }

    public static void paidHealth(final LivingEntity caster) {
        if (caster instanceof ServerPlayer player && Warlocks.follows(player, SpellSchool.BLOOD)) {
            progress(player).paidTick = player.level().getGameTime();
        }
    }

    public static void cast(final ServerPlayer player, final Spell spell) {
        if (!Warlocks.follows(player, spell.school()) || !UTILITY.contains(spell.id().getPath())) {
            return;
        }
        double amount = FolioManaHandler.inCombat(player)
            ? WarlockRules.UTILITY_IN_COMBAT : WarlockRules.UTILITY_OUT_OF_COMBAT;
        long now = player.level().getGameTime();
        Progress progress = progress(player);
        if (spell.school() == SpellSchool.BLOOD && now - progress.paidTick <= PAID_TICKS) {
            amount *= WarlockRules.TENET_MULTIPLIER;
        }
        if (spell.school() == SpellSchool.ARCANE) {
            noteArcane(progress, now, amount);
        }
        add(player, amount);
    }

    public static void healed(final LivingEntity healer, final LivingEntity target, final float restored) {
        if (!(healer instanceof ServerPlayer player) || !(target instanceof Player) || target == healer) {
            return;
        }
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            return;
        }
        double amount = restored * WarlockRules.HEAL_DEVOTION;
        long now = player.level().getGameTime();
        if (pact == SpellSchool.HOLY
            || pact == SpellSchool.BLOOD && now - progress(player).paidTick <= PAID_TICKS) {
            amount *= WarlockRules.TENET_MULTIPLIER;
        }
        add(player, amount);
    }

    public static boolean isHostile(final LivingEntity target, final Player attacker) {
        if (target == attacker || target instanceof Player || target instanceof ArmorStand
            || target instanceof BloodThrallEntity
            || target instanceof OwnableEntity pet && pet.getOwnerReference() != null) {
            return false;
        }
        return target instanceof Enemy || target instanceof Mob mob && mob.getTarget() instanceof Player;
    }

    static @Nullable SpellSchool schoolFor(final DamageSource source) {
        if (weaponSchool != null) {
            return weaponSchool;
        }
        Entity direct = source.getDirectEntity();
        if (direct != null && SPELL_PROJECTILES.containsKey(direct)) {
            return SPELL_PROJECTILES.get(direct);
        }
        boolean bond = source.typeHolder().unwrapKey()
            .filter(key -> key.identifier().getNamespace().equals(Folio.MOD_ID))
            .map(key -> key.identifier().getPath())
            .filter(path -> path.equals("tether_bond") || path.equals("voodoo_hex"))
            .isPresent();
        return bond ? SpellSchool.BLOOD : SpellbookBonuses.schoolOf(source);
    }

    private static void damaged(final ServerLevel level, final LivingEntity target, final DamageSource source,
                                final float lost) {
        ServerPlayer player = null;
        SpellSchool school = null;
        boolean poison = false;
        if (source.getEntity() instanceof ServerPlayer attacker) {
            player = attacker;
            school = schoolFor(source);
        } else if (source.is(DamageTypes.MAGIC) && source.getEntity() == null && target.hasEffect(MobEffects.POISON)) {
            Poisoner poisoner = POISONERS.get(target.getUUID());
            if (poisoner != null && poisoner.until() >= level.getGameTime()) {
                player = level.getServer().getPlayerList().getPlayer(poisoner.player());
                school = SpellSchool.NATURE;
                poison = true;
            }
        }
        if (player == null) {
            return;
        }
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null || !isHostile(target, player)) {
            return;
        }
        long now = level.getGameTime();
        Progress progress = progress(player);

        if (school == null && !poison) {
            if (pact == SpellSchool.ARCANE && com.aura.lamplight.folio.effect.DamageEffectHooks.isMelee(source)
                && now - progress.arcaneTick <= FOLLOW_UP_TICKS && progress.arcaneEarned > 0.0D) {
                credit(player, progress, target, progress.arcaneEarned * TENET_BONUS);
                progress.arcaneEarned = 0.0D;
            }
            return;
        }
        if (school != pact) {
            return;
        }

        double amount = lost * WarlockRules.DAMAGE_DEVOTION;
        if (meetsDamageTenet(pact, player, source, progress, now)) {
            amount *= WarlockRules.TENET_MULTIPLIER;
        }
        if (pact == SpellSchool.LIGHTNING) {
            amount = cluster(player, progress, target, amount, now);
        }
        double granted = credit(player, progress, target, amount);
        if (pact == SpellSchool.ARCANE) {
            noteArcane(progress, now, granted);
        }
    }

    private static boolean meetsDamageTenet(final SpellSchool pact, final ServerPlayer player,
                                            final DamageSource source, final Progress progress, final long now) {
        return switch (pact) {
            case FLAME -> isType(source, "folio_burn_explosion");
            case BLOOD -> isType(source, "folio_rupture") || now - progress.paidTick <= PAID_TICKS;
            case WIND -> !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger();
            case HOLY -> isType(source, "folio_retribution");
            default -> false;
        };
    }

    private static boolean isType(final DamageSource source, final String path) {
        return source.typeHolder().unwrapKey()
            .filter(key -> key.identifier().getNamespace().equals(Folio.MOD_ID)
                && key.identifier().getPath().equals(path))
            .isPresent();
    }

    private static double cluster(final ServerPlayer player, final Progress progress, final LivingEntity target,
                                  final double amount, final long now) {
        if (now - progress.clusterTick > CLUSTER_TICKS) {
            progress.cluster.clear();
            progress.clusterUnpaid = 0.0D;
            progress.clusterTick = now;
        }
        progress.cluster.add(target.getUUID());
        if (progress.cluster.size() < 2) {
            progress.clusterUnpaid += amount;
            return amount;
        }
        if (progress.clusterUnpaid > 0.0D) {
            add(player, progress.clusterUnpaid * TENET_BONUS);
            progress.clusterUnpaid = 0.0D;
        }
        return amount * WarlockRules.TENET_MULTIPLIER;
    }

    private static void noteArcane(final Progress progress, final long now, final double amount) {
        if (now - progress.arcaneTick > CLUSTER_TICKS) {
            progress.arcaneEarned = 0.0D;
        }
        progress.arcaneTick = now;
        progress.arcaneEarned += amount;
    }

    private static double credit(final ServerPlayer player, final Progress progress, final LivingEntity target,
                                 final double raw) {
        long day = player.level().getGameTime() / 24000L;
        Warlocks.Farm farm = player.getAttached(Warlocks.FARM);
        Map<String, Double> earned = farm == null || farm.day() != day ? new HashMap<>() : new HashMap<>(farm.earned());
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        double before = earned.getOrDefault(type, 0.0D);
        double granted = WarlockRules.fromMob(raw, before, MobOrigin.fromSpawner(target));
        earned.put(type, before + granted);
        player.setAttached(Warlocks.FARM, new Warlocks.Farm(day, Map.copyOf(earned)));

        Fight fight = progress.fights.computeIfAbsent(target.getUUID(), id -> new Fight());
        fight.earned += granted;
        fight.tick = player.level().getGameTime();
        add(player, granted);
        return granted;
    }

    private static void died(final LivingEntity entity) {
        boolean cold = Frozen.is(entity) || SchoolEffects.stacks(entity, SchoolStatus.CHILL) > 0;
        boolean poisoned = entity.hasEffect(MobEffects.POISON);
        for (Map.Entry<UUID, Progress> entry : PROGRESS.entrySet()) {
            Fight fight = entry.getValue().fights.remove(entity.getUUID());
            if (fight == null || !(entity.level() instanceof ServerLevel level)) {
                continue;
            }
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            SpellSchool pact = Warlocks.pact(player);
            if (pact == SpellSchool.ICE && cold || pact == SpellSchool.NATURE && poisoned) {
                add(player, fight.earned * TENET_BONUS);
            }
        }
        POISONERS.remove(entity.getUUID());
    }

    private static Progress progress(final ServerPlayer player) {
        return PROGRESS.computeIfAbsent(player.getUUID(), id -> new Progress());
    }

    public static void forgetProgress(final ServerPlayer player) {
        PROGRESS.remove(player.getUUID());
    }

    public static void add(final ServerPlayer player, final double amount) {
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null || amount <= 0.0D) {
            return;
        }
        WarlockData data = Warlocks.data(player);
        WarlockData.God before = data.god(pact);
        WarlockData.God after = before.withDevotion(before.devotion() + amount);
        player.setAttached(Warlocks.DATA, data.withGod(pact, after));
        if (after.rank() > before.rank()) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 0.8F, 0.7F);
            player.sendSystemMessage(Component.translatable("message.lamplight.devotion.rank",
                God.name(pact), Component.translatable("rank.lamplight.warlock." + after.rank()))
                .withColor(God.color(pact)));
            Pacts.sync(player);
        }
        if (after.points() > before.points()) {
            player.sendSystemMessage(Component.translatable("message.lamplight.devotion.point", God.name(pact))
                .withStyle(ChatFormatting.AQUA));
        }
    }

    public static void set(final ServerPlayer player, final double amount) {
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            return;
        }
        WarlockData data = Warlocks.data(player);
        WarlockData.God god = data.god(pact).withDevotion(Math.max(0.0D, amount));
        god = god.withNodes(DevotionTree.trim(pact, god.nodes(), god.points()));
        player.setAttached(Warlocks.DATA, data.withGod(pact, god));
        Pacts.sync(player);
    }

    public static void unlock(final ServerPlayer player, final String nodeId) {
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            return;
        }
        WarlockData data = Warlocks.data(player);
        WarlockData.God god = data.god(pact);
        DevotionTree.Check check = DevotionTree.check(pact, god.nodes(), nodeId, god.points());
        if (check != DevotionTree.Check.OK) {
            if (check != DevotionTree.Check.UNKNOWN) {
                player.sendOverlayMessage(Component.translatable(
                    "devotion.lamplight.fail." + check.name().toLowerCase(java.util.Locale.ROOT))
                    .withStyle(ChatFormatting.RED));
            }
            return;
        }
        java.util.List<String> nodes = new java.util.ArrayList<>(god.nodes());
        nodes.add(nodeId);
        player.setAttached(Warlocks.DATA, data.withGod(pact, god.withNodes(java.util.List.copyOf(nodes))));
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    public static void initialize() {
        com.aura.lamplight.folio.effect.DamageEffectHooks.registerHealthLoss(Devotion::damaged);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> died(entity));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forgetProgress(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 600 != 0) {
                return;
            }
            long now = server.overworld().getGameTime();
            PROGRESS.values().forEach(progress ->
                progress.fights.values().removeIf(fight -> now - fight.tick > FIGHT_MEMORY_TICKS));
            POISONERS.values().removeIf(poisoner -> poisoner.until() < now);
        });
    }
}
