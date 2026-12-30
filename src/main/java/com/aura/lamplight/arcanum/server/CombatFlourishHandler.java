package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.enchantment.BlightModel;
import com.aura.lamplight.arcanum.enchantment.MeasureModel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.RallyModel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CombatFlourishHandler {
    private CombatFlourishHandler() {}

    private record Rallying(Player holder, RallyModel.State state, Map<UUID, Long> attackers) {}
    private record Blighted(LivingEntity victim, long until, int level) {}
    private record Measuring(LivingEntity holder, MeasureModel.State<LivingEntity> state) {}

    private static final Map<UUID, Blighted> BLIGHTED = new HashMap<>();
    private static final Map<UUID, Measuring> MEASURING = new HashMap<>();
    private static final Map<UUID, Measuring> UNRAVELLING = new HashMap<>();
    private static final Map<UUID, Rallying> RALLYING = new HashMap<>();

    private static final int UNRAVEL_HITS = 3;
    private static final double RALLY_RADIUS = 8.0D;
    private static final int RALLY_DURATION_TICKS = 300;
    private static final long RALLY_GRUDGE_TICKS = 600L;
    private static final float PARRY_CREDIT = 6.0F;

    public static final TagKey<MobEffect> UNRAVEL_IMMUNE =
            TagKey.create(Registries.MOB_EFFECT, Arcanum.id("unravel_immune"));

    static void afterMeleeHit(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim, long now) {
        if (attacker == victim) return;

        shackle(weapon, victim);
        unravel(level, attacker, weapon, victim, now);

        int blight = ArsenalHandler.lvl(weapon, ArcanumEnchantments.BLIGHT);
        if (blight > 0) {
            Blighted old = BLIGHTED.get(victim.getUUID());
            if (old != null && old.victim() == victim && old.until() > now) blight = Math.max(blight, old.level());
            BLIGHTED.put(victim.getUUID(), new Blighted(victim, now + BlightModel.DURATION_TICKS, blight));
            level.sendParticles(ParticleTypes.WITCH, victim.getX(), victim.getY(0.6D), victim.getZ(), 5, 0.25D, 0.35D, 0.25D, 0.0D);
        }

        if (ArsenalHandler.lvl(weapon, ArcanumEnchantments.MEASURE) > 0) {
            Measuring old = MEASURING.get(attacker.getUUID());
            MeasureModel.State<LivingEntity> before = old != null && old.holder() == attacker ? old.state() : null;
            MeasureModel.State<LivingEntity> after = MeasureModel.hit(before, victim, now, charged(attacker));
            MEASURING.put(attacker.getUUID(), new Measuring(attacker, after));

            int had = before != null && before.target() == after.target() ? before.stacks() : 0;
            if (after.stacks() > had) {
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, attacker.getX(), attacker.getY(1.0D), attacker.getZ(),
                        after.stacks() * 2, 0.3D, 0.3D, 0.3D, 0.1D);
                if (after.stacks() == MeasureModel.MAX_STACKS) {
                    level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.8F);
                }
            }
        }
    }

    private static void shackle(ItemStack weapon, LivingEntity victim) {
        int lvl = ArsenalHandler.lvl(weapon, ArcanumEnchantments.SHACKLE);
        if (lvl <= 0 || !(victim instanceof ServerPlayer player)) return;
        int ticks = 20 + 40 * lvl;
        ShieldCooldowns.extend(player, new ItemStack(Items.ENDER_PEARL), ticks);
        ShieldCooldowns.extend(player, new ItemStack(Items.CHORUS_FRUIT), ticks);
        ShieldCooldowns.extend(player, new ItemStack(Items.WIND_CHARGE), ticks);
    }

    private static void unravel(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim, long now) {
        if (ArsenalHandler.lvl(weapon, ArcanumEnchantments.UNRAVEL) <= 0) return;
        Measuring old = UNRAVELLING.get(attacker.getUUID());
        MeasureModel.State<LivingEntity> before = old != null && old.holder() == attacker ? old.state() : null;
        MeasureModel.State<LivingEntity> after = MeasureModel.hit(before, victim, now, charged(attacker));
        if (after.stacks() >= UNRAVEL_HITS) {
            strip(level, victim);
            after = new MeasureModel.State<>(victim, 0, now);
        }
        UNRAVELLING.put(attacker.getUUID(), new Measuring(attacker, after));
    }

    private static void strip(ServerLevel level, LivingEntity victim) {
        List<Holder<MobEffect>> removable = new ArrayList<>();
        for (MobEffectInstance effect : victim.getActiveEffects()) {
            if (!effect.isAmbient() && effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL
                    && !effect.getEffect().is(UNRAVEL_IMMUNE)) {
                removable.add(effect.getEffect());
            }
        }
        if (removable.isEmpty()) return;
        victim.removeEffect(removable.get(victim.getRandom().nextInt(removable.size())));
        level.sendParticles(ParticleTypes.ENCHANT, victim.getX(), victim.getY(1.0D), victim.getZ(), 24, 0.3D, 0.4D, 0.3D, 0.5D);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.5F);
    }

    public static void onBlock(LivingEntity blocker, DamageSource source, float blocked) {
        if (blocked <= 0.0F || !(blocker instanceof ServerPlayer player)
                || !(blocker.level() instanceof ServerLevel level)) return;
        ItemStack shield = player.getItemBlockingWith();
        if (shield == null) return;
        int lvl = ArsenalHandler.lvl(shield, ArcanumEnchantments.RALLY);
        if (lvl <= 0 || !(source.getEntity() instanceof LivingEntity attacker) || attacker == player) return;

        long now = level.getGameTime();
        Rallying old = RALLYING.get(player.getUUID());
        boolean same = old != null && old.holder() == player;
        Map<UUID, Long> attackers = same ? old.attackers() : new HashMap<>();
        attackers.put(attacker.getUUID(), now);
        RallyModel.Result result = RallyModel.block(same ? old.state() : null, blocked, now, lvl);
        RALLYING.put(player.getUUID(), new Rallying(player, result.state(), attackers));
        if (result.rallied()) rally(level, player, attackers, now);
    }

    static void onParry(ServerPlayer player, DamageSource source) {
        onBlock(player, source, PARRY_CREDIT);
    }

    private static void rally(ServerLevel level, ServerPlayer holder, Map<UUID, Long> attackers, long now) {
        for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, holder.getBoundingBox().inflate(RALLY_RADIUS),
                e -> e.isAlive() && (e == holder || isRallyAlly(holder, e, attackers, now)))) {
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, RALLY_DURATION_TICKS, 0, false, true));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY(1.0D), ally.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.0D);
        }
        level.playSound(null, holder.getX(), holder.getY(), holder.getZ(),
                SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    private static boolean isRallyAlly(ServerPlayer holder, LivingEntity other, Map<UUID, Long> attackers, long now) {
        if (other instanceof TamableAnimal pet) return pet.isOwnedBy(holder);
        if (!(other instanceof Player player) || player.isSpectator()) return false;
        if (holder.getTeam() != null) return holder.isAlliedTo(player);
        Long hitShield = attackers.get(player.getUUID());
        return (hitShield == null || now - hitShield > RALLY_GRUDGE_TICKS)
                && !ArsenalHandler.recentlyFought(holder.getUUID(), player.getUUID(), now, RALLY_GRUDGE_TICKS);
    }

    private static boolean charged(LivingEntity attacker) {
        if (!(attacker instanceof Player player)) return true;
        return player.isUsingItem() || RebuildHandler.fullyCharged(player);
    }

    static float modifyIncoming(LivingEntity victim, LivingEntity attacker, float amount, long now) {
        Measuring measuring = MEASURING.get(victim.getUUID());
        if (attacker == null || measuring == null || measuring.holder() != victim) return amount;
        int level = Math.max(ArsenalHandler.lvl(victim.getMainHandItem(), ArcanumEnchantments.MEASURE),
                ArsenalHandler.lvl(victim.getOffhandItem(), ArcanumEnchantments.MEASURE));
        return amount * MeasureModel.damageMultiplier(measuring.state(), attacker, now, level);
    }

    public static float modifyHealing(LivingEntity entity, float amount) {
        if (amount <= 0.0F || !(entity.level() instanceof ServerLevel level)) return amount;
        Blighted blighted = BLIGHTED.get(entity.getUUID());
        if (blighted == null || blighted.victim() != entity || blighted.until() <= level.getGameTime()) return amount;
        return amount * BlightModel.healingMultiplier(blighted.level());
    }

    static void tick(long now) {
        if (now % 20L != 0L) return;
        BLIGHTED.values().removeIf(b -> b.until() <= now || b.victim().isRemoved());
        MEASURING.values().removeIf(m -> m.state().expired(now) || m.holder().isRemoved());
        UNRAVELLING.values().removeIf(m -> m.state().expired(now) || m.holder().isRemoved());
        RALLYING.values().removeIf(r -> r.holder().isRemoved()
                || (now >= r.state().readyAt() && now - r.state().lastBlock() > RALLY_GRUDGE_TICKS));
    }

    static void clearPlayer(UUID id) {
        BLIGHTED.remove(id);
        MEASURING.remove(id);
        UNRAVELLING.remove(id);
        RALLYING.remove(id);
    }
}
