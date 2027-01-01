package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.spell.SpellSchool;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;

public final class Passives {
    private Passives() {}

    private static final int MELEE_COOLDOWN_CUT = 10;
    private static final int CLEANSE_INTERVAL = 40;
    private static final int ABSORPTION_TICKS = 8 * 20;
    private static final float SHATTER_DAMAGE = 8.0F;
    private static final double BURST_RADIUS = 3.5D;

    private static final Map<UUID, Long> LAST_CUT = new HashMap<>();
    private static final Map<UUID, Long> LAST_CLEANSE = new HashMap<>();
    private static final Map<UUID, Long> ABSORPTION_UNTIL = new HashMap<>();

    private static double value(final ServerPlayer player, final double base, final double step) {
        return WarlockRules.scaled(Warlocks.rank(player), base, step)
            * (1.0D + Warlocks.node(player, DevotionTree.PASSIVE) * DevotionTree.PASSIVE_PER_RANK);
    }

    private static @Nullable ServerPlayer follower(final @Nullable Entity entity, final SpellSchool school) {
        return entity instanceof ServerPlayer player && Warlocks.follows(player, school) ? player : null;
    }

    private static boolean keystone(final @Nullable Entity entity, final String id) {
        return entity instanceof ServerPlayer && Warlocks.has(entity, id);
    }

    public static int bonusStacks(final SchoolStatus status, final @Nullable LivingEntity source) {
        return status == SchoolStatus.VOID && keystone(source, DevotionTree.ARCANE_FOCUS) ? 1 : 0;
    }

    public static double durationScale(final SchoolStatus status, final @Nullable LivingEntity source) {
        double scale = 1.0D
            + Warlocks.node(source, DevotionTree.STATUS_DURATION) * DevotionTree.STATUS_DURATION_PER_RANK;
        if (status == SchoolStatus.BURN && keystone(source, DevotionTree.FLAME_CINDER)) {
            scale *= 1.5D;
        }
        return scale;
    }

    public static int freezeTicks(final int ticks, final @Nullable LivingEntity source) {
        return keystone(source, DevotionTree.ICE_LASTING) ? ticks * 3 / 2 : ticks;
    }

    public static float burnTick(final float damage, final @Nullable LivingEntity applier) {
        return keystone(applier, DevotionTree.FLAME_CINDER) ? damage * 1.5F : damage;
    }

    public static void burnExploded(final ServerLevel level, final LivingEntity target,
                                    final @Nullable LivingEntity source, final float damage) {
        if (!(source instanceof ServerPlayer player) || !keystone(player, DevotionTree.FLAME_BLAST)) {
            return;
        }
        SpellKit.later(1, () -> {
            for (LivingEntity near : SpellCombat.harmableNear(level, player, target.position(), BURST_RADIUS)) {
                if (near != target) {
                    SpellCombat.damage(level, player, near, SpellSchool.FLAME, damage * 0.5F, 0);
                }
            }
        });
    }

    public static double chainRadius(final double radius, final LivingEntity attacker) {
        return keystone(attacker, DevotionTree.LIGHTNING_REACH) ? radius * 1.6D : radius;
    }

    public static float chainDamage(final float damage, final LivingEntity attacker) {
        return keystone(attacker, DevotionTree.LIGHTNING_POWER) ? damage * 1.5F : damage;
    }

    public static float judgementPerStack(final float perStack, final @Nullable LivingEntity applier) {
        return keystone(applier, DevotionTree.HOLY_VERDICT) ? perStack + 0.05F : perStack;
    }

    public static int swirlNeeded(final ServerPlayer player, final int stacks) {
        return keystone(player, DevotionTree.WIND_FLOW) ? Math.min(stacks, 7) : stacks;
    }

    public static void swirlReset(final ServerPlayer player) {
        if (follower(player, SpellSchool.WIND) != null) {
            FolioManaHandler.restore(player, value(player, 6.0D, 2.0D));
        }
    }

    public static void voidStruck(final @Nullable Entity attacker) {
        ServerPlayer player = follower(attacker, SpellSchool.ARCANE);
        if (player != null) {
            FolioManaHandler.restore(player, value(player, 4.0D, 1.0D));
        }
    }

    public static void resilienceSpent(final LivingEntity target) {
        ServerPlayer player = follower(target, SpellSchool.NATURE);
        if (player != null) {
            SpellKit.later(1, () -> {
                if (player.isAlive()) {
                    player.heal((float) value(player, 1.0D, 0.5D));
                }
            });
        }
    }

    public static void healed(final LivingEntity healer, final LivingEntity target, final float restored,
                              final float overflow) {
        ServerPlayer player = follower(healer, SpellSchool.HOLY);
        if (player == null) {
            return;
        }
        if (overflow > 0.0F) {
            float wanted = (float) (overflow * value(player, 0.30D, 0.10D));
            float cap = (float) WarlockRules.scaled(Warlocks.rank(player), 4.0D, 1.0D);
            grantAbsorption(target, Math.min(wanted, cap), cap);
        }
        if (restored > 0.0F && keystone(player, DevotionTree.HOLY_CLEANSE)) {
            cleanse(target);
        }
    }

    private static void grantAbsorption(final LivingEntity target, final float amount, final float cap) {
        AttributeInstance max = target.getAttribute(Attributes.MAX_ABSORPTION);
        if (max == null || amount <= 0.0F) {
            return;
        }
        max.addOrUpdateTransientModifier(new AttributeModifier(Folio.id("warlock_overheal"), cap,
            AttributeModifier.Operation.ADD_VALUE));
        float have = target.getAbsorptionAmount();
        target.setAbsorptionAmount(Math.max(have, Math.min(cap, have + amount)));
        ABSORPTION_UNTIL.put(target.getUUID(), target.level().getGameTime() + ABSORPTION_TICKS);
    }

    private static void cleanse(final LivingEntity target) {
        long now = target.level().getGameTime();
        Long last = LAST_CLEANSE.get(target.getUUID());
        if (last != null && now - last < CLEANSE_INTERVAL) {
            return;
        }
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                LAST_CLEANSE.put(target.getUUID(), now);
                target.removeEffect(effect.getEffect());
                return;
            }
        }
    }

    private static float modify(final ServerLevel level, final LivingEntity target, final DamageSource source,
                                final float damage) {
        ServerPlayer ice = follower(target, SpellSchool.ICE);
        if (ice != null && source.getEntity() instanceof LivingEntity attacker
            && (Frozen.is(attacker) || SchoolEffects.stacks(attacker, SchoolStatus.CHILL) > 0)) {
            return damage * (float) Math.max(0.0D, 1.0D - value(ice, 0.08D, 0.03D));
        }
        ServerPlayer wind = follower(target, SpellSchool.WIND);
        if (wind != null && source.is(DamageTypeTags.IS_FALL)) {
            return damage * (float) Math.max(0.0D, 1.0D - value(wind, 0.20D, 0.05D));
        }
        return damage;
    }

    private static void healthLost(final ServerLevel level, final LivingEntity target, final DamageSource source,
                                   final float lost) {
        if (!(source.getEntity() instanceof ServerPlayer player) || player == target) {
            return;
        }
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            return;
        }
        SpellSchool school = Devotion.schoolFor(source);
        if (DamageEffectHooks.isMelee(source)) {
            if (pact == SpellSchool.ARCANE && keystone(player, DevotionTree.ARCANE_EDGE)
                || pact == SpellSchool.BLOOD && keystone(player, DevotionTree.BLOOD_EDGE)) {
                cutCooldowns(player, pact);
            }
        }
        if (school != pact) {
            return;
        }
        switch (pact) {
            case LIGHTNING -> {
                if (source.typeHolder().unwrapKey()
                    .filter(key -> key.identifier().equals(Folio.id("folio_shock_chain"))).isPresent()) {
                    FolioManaHandler.restore(player, value(player, 1.0D, 0.5D));
                }
            }
            case BLOOD -> player.heal((float) (lost * value(player, 0.04D, 0.015D)));
            case WIND -> {
                if (keystone(player, DevotionTree.WIND_GALE) && !source.is(DamageTypeTags.NO_KNOCKBACK)) {
                    double x = player.getX() - target.getX();
                    double z = player.getZ() - target.getZ();
                    SpellKit.later(1, () -> {
                        if (target.isAlive()) {
                            target.knockback(0.9D, x, z, source, lost);
                            target.hurtMarked = true;
                        }
                    });
                }
            }
            default -> {
            }
        }
    }

    private static void cutCooldowns(final ServerPlayer player, final SpellSchool school) {
        long now = player.level().getGameTime();
        Long last = LAST_CUT.get(player.getUUID());
        if (last == null || now - last >= MELEE_COOLDOWN_CUT) {
            LAST_CUT.put(player.getUUID(), now);
            FolioCastHandler.reduceCooldowns(player, school, MELEE_COOLDOWN_CUT);
        }
    }

    private static void died(final LivingEntity entity, final DamageSource source) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (SchoolEffects.stacks(entity, SchoolStatus.BURN) > 0) {
            LivingEntity burner = SchoolEffects.applier(level, entity, SchoolStatus.BURN);
            ServerPlayer flame = follower(burner != null ? burner : source.getEntity(), SpellSchool.FLAME);
            if (flame != null && flame != entity && Devotion.isHostile(entity, flame)) {
                FolioManaHandler.restore(flame, value(flame, 8.0D, 3.0D));
            }
        }
        if (!(source.getEntity() instanceof ServerPlayer killer) || killer == entity) {
            return;
        }
        if (Frozen.is(entity) && keystone(killer, DevotionTree.ICE_SHATTER)) {
            SpellKit.later(1, () -> {
                for (LivingEntity near : SpellCombat.harmableNear(level, killer, entity.position(), BURST_RADIUS)) {
                    SpellCombat.damage(level, killer, near, SpellSchool.ICE, SHATTER_DAMAGE, 1);
                }
            });
        }
        MobEffectInstance poison = entity.getEffect(MobEffects.POISON);
        if (poison != null && keystone(killer, DevotionTree.NATURE_BLIGHT)) {
            int duration = Math.max(100, poison.getDuration());
            for (LivingEntity near : SpellCombat.harmableNear(level, killer, entity.position(), BURST_RADIUS)) {
                near.addEffect(new MobEffectInstance(MobEffects.POISON, duration, poison.getAmplifier()));
                Devotion.poisoned(near, killer, duration);
            }
        }
    }

    public static void initialize() {
        DamageEffectHooks.registerModifier(Passives::modify);
        DamageEffectHooks.registerHealthLoss(Passives::healthLost);
        ServerLivingEntityEvents.AFTER_DEATH.register(Passives::died);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            LAST_CUT.remove(id);
            LAST_CLEANSE.remove(id);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ABSORPTION_UNTIL.isEmpty() || server.getTickCount() % 10 != 0) {
                return;
            }
            long now = server.overworld().getGameTime();
            ABSORPTION_UNTIL.entrySet().removeIf(entry -> {
                if (entry.getValue() > now) {
                    return false;
                }
                for (ServerLevel level : server.getAllLevels()) {
                    if (level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                        AttributeInstance max = living.getAttribute(Attributes.MAX_ABSORPTION);
                        if (max != null) {
                            max.removeModifier(Folio.id("warlock_overheal"));
                            living.setAbsorptionAmount(Math.min(living.getAbsorptionAmount(), living.getMaxAbsorption()));
                        }
                    }
                }
                return true;
            });
        });
    }
}
