package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.fx.HullFx;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class LightningSpells {
    private LightningSpells() {}

    public static final Spell CONDUCTOR = Spells.register(new Conductor());
    public static final Spell CHAIN_SURGE = Spells.register(new ChainSurge());
    public static final Spell STORMCALL = Spells.register(new Stormcall());
    public static final Spell STATIC_FIELD = Spells.register(new StaticField());
    public static final Spell SHOCK = Spells.register(new Shock());

    public static void init() {
    }

    public static void registerHooks() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register(LightningSpells::afterDamage);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            TETHERS.remove(handler.getPlayer().getUUID());
            CHAINS.remove(handler.getPlayer().getUUID());
        });
        DamageEffectHooks.registerModifier((level, target, source, damage) -> {
            if (damage <= 0.0F || !(target instanceof ServerPlayer player) || !TimedBuffs.active(player, STATIC_FIELD)) {
                return damage;
            }
            if (DamageEffectHooks.isMelee(source) && source.getEntity() instanceof LivingEntity attacker
                && SpellCombat.canHarm(player, attacker)) {
                StaticField.retaliate(level, player, attacker);
            }
            return damage;
        });
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static Vec3 hand(final Player caster) {
        return caster.getEyePosition().add(caster.getViewVector(1.0F).scale(0.8D)).add(0.0D, -0.3D, 0.0D);
    }

    private static Vec3 center(final LivingEntity entity) {
        return entity.getBoundingBox().getCenter();
    }

    static void zap(final Fx fx, final Vec3 from, final Vec3 to, final float width) {
        fx.bolt(from, to, Fx.Palette.LIGHTNING.highlight(), width, 5);
        fx.bolt(from, to, Fx.Palette.LIGHTNING.deep(), width * 2.2F, 4);
    }

    private static final class Tether {
        final List<UUID> targets = new ArrayList<>();
        float share;
        boolean sharing;
    }

    private static final Map<UUID, Tether> TETHERS = new HashMap<>();

    private static void afterDamage(final LivingEntity entity, final DamageSource source, final float base, final float taken, final boolean blocked) {
        if (taken <= 0.0F || !(entity.level() instanceof ServerLevel level) || TETHERS.isEmpty()
            || !(source.getEntity() instanceof Player caster)) {
            return;
        }
        Tether tether = TETHERS.get(caster.getUUID());
        if (tether == null || tether.sharing || !tether.targets.contains(entity.getUUID())) {
            return;
        }
        tether.sharing = true;
        try {
            Fx fx = Fx.on(level);
            for (UUID id : new ArrayList<>(tether.targets)) {
                if (id.equals(entity.getUUID()) || !(level.getEntity(id) instanceof LivingEntity other) || !other.isAlive()) {
                    continue;
                }
                SpellCombat.damage(level, caster, other, SpellSchool.LIGHTNING, taken * tether.share, 0);
                zap(fx, center(entity), center(other), 0.2F);
            }
        } finally {
            tether.sharing = false;
        }
    }

    public static final class Conductor extends ChanneledSpell {
        public Conductor() {
            super(Folio.id("conductor"), Component.translatable("spell.lamplight.conductor"),
                SpellSchool.LIGHTNING, 14, 0.7D, 20 * 16, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SPREAD; }
        @Override public int maxChannelTicks(final int level) { return tier(level, 100, 120, 140, 160, 200); }
        static int count(final int level) { return tier(level, 2, 2, 3, 3, 4); }
        static float share(final int level) { return (float) tierD(level, 0.30, 0.38, 0.45, 0.52, 0.60); }
        private static final double RANGE = 22.0D;

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            Vec3 focus = SpellCombat.aimPoint(level, caster, 20.0D);
            List<LivingEntity> near = SpellCombat.harmableNear(level, caster, focus, 10.0D);
            near.removeIf(e -> !SpellCombat.hasLineOfSight(level, caster.getEyePosition(), e)
                || e.distanceTo(caster) > RANGE);
            Tether tether = new Tether();
            tether.share = share(spellLevel);
            for (LivingEntity e : near) {
                if (tether.targets.size() >= count(spellLevel)) {
                    break;
                }
                tether.targets.add(e.getUUID());
            }
            if (tether.targets.size() < 2) {
                SpellKit.fail(caster, "conductor.no_targets");
                return;
            }
            TETHERS.put(caster.getUUID(), tether);
            SpellKit.sound(level, caster, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 2.0F);
            SpellKit.sound(level, caster, SoundEvents.BEACON_ACTIVATE, 0.8F, 2.0F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            Tether tether = TETHERS.get(caster.getUUID());
            if (tether == null) {
                return false;
            }
            List<LivingEntity> alive = new ArrayList<>();
            for (UUID id : new ArrayList<>(tether.targets)) {
                if (level.getEntity(id) instanceof LivingEntity e && e.isAlive() && e.distanceTo(caster) <= RANGE + 6.0D) {
                    alive.add(e);
                } else {
                    tether.targets.remove(id);
                }
            }
            if (alive.size() < 2) {
                return false;
            }
            Fx fx = Fx.on(level);
            if (heldTicks % 2 == 0) {
                Vec3 prev = hand(caster);
                for (LivingEntity e : alive) {
                    Vec3 c = center(e);
                    zap(fx, prev, c, prev == null ? 0.15F : 0.14F);
                    prev = c;
                }
                if (alive.size() > 2) {
                    zap(fx, center(alive.get(alive.size() - 1)), center(alive.get(0)), 0.1F);
                }
            }
            for (LivingEntity e : alive) {
                if (heldTicks % 4 == 0) {
                    fx.glyph(FxSprite.RING_THIN, e.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.LIGHTNING.primary(), 1.1F, 6);
                    fx.sparks(center(e), 2, 0.12D, Fx.Palette.LIGHTNING.highlight(), 0.07F, 7);
                }
                if (heldTicks % 20 == 10) {
                    SpellCombat.damage(level, caster, e, SpellSchool.LIGHTNING, 0.0F + 0.5F, 1);
                }
            }
            if (heldTicks % 12 == 0) {
                SpellKit.sound(level, caster, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.25F, 2.0F);
            }
            return true;
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            Tether tether = TETHERS.remove(caster.getUUID());
            if (tether == null) {
                return;
            }
            Fx fx = Fx.on(level);
            for (UUID id : tether.targets) {
                if (level.getEntity(id) instanceof LivingEntity e) {
                    fx.burst(center(e), Fx.Palette.LIGHTNING.primary(), 0.6F);
                }
            }
            SpellKit.sound(level, caster, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.6F);
        }
    }

    private static final class Chain {
        final Set<UUID> hit = new HashSet<>();
        Vec3 from;
        long lastTick;
    }

    private static final Map<UUID, Chain> CHAINS = new HashMap<>();

    public static final class ChainSurge extends MultiCastSpell {
        public ChainSurge() {
            super(Folio.id("chain_surge"), Component.translatable("spell.lamplight.chain_surge"),
                SpellSchool.LIGHTNING, 20, 20 * 14, true, 4, 20 * 4);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public int casts(final int level) { return tier(level, 3, 4, 4, 5, 6); }
        @Override public CastPose pose() { return CastPose.PALM; }
        static double arcRange(final int level) { return tierD(level, 7.0, 8.0, 9.0, 10.0, 12.0); }
        static float damage(final int level) { return (float) tierD(level, 3.5, 4.5, 6.0, 7.5, 9.5); }
        static int shock(final int level) { return tier(level, 2, 2, 3, 3, 4); }

        @Override
        public void castAt(final ServerLevel level, final Player caster, final ItemStack source, final int index) {
            int spellLevel = levelOf(source);
            Chain chain = CHAINS.computeIfAbsent(caster.getUUID(), id -> new Chain());
            long now = level.getGameTime();
            if (index == 0 || now - chain.lastTick > castWindowTicks() + 20) {
                chain.hit.clear();
                chain.from = null;
            }
            chain.lastTick = now;

            Vec3 origin = chain.from != null ? chain.from : hand(caster);
            LivingEntity next;
            if (chain.hit.isEmpty()) {
                next = SpellCombat.aimedEntity(level, caster, 26.0D, e -> SpellCombat.canHarm(caster, e));
                if (next == null) {
                    List<LivingEntity> near = SpellCombat.harmableNear(level, caster, caster.getEyePosition(), 16.0D);
                    Vec3 view = caster.getViewVector(1.0F);
                    near.removeIf(e -> center(e).subtract(caster.getEyePosition()).normalize().dot(view) < 0.7D
                        || !SpellCombat.hasLineOfSight(level, caster.getEyePosition(), e));
                    next = near.isEmpty() ? null : near.get(0);
                }
            } else {
                Vec3 at = origin;
                List<LivingEntity> near = SpellCombat.harmableNear(level, caster, at, arcRange(spellLevel));
                near.removeIf(e -> chain.hit.contains(e.getUUID()) || !SpellCombat.hasLineOfSight(level, at, e));
                near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
                next = near.isEmpty() ? null : near.get(0);
            }
            Fx fx = Fx.on(level);
            if (next == null) {
                if (chain.hit.isEmpty()) {
                    SpellKit.fail(caster, "chain_surge.no_target");
                } else {
                    fx.burst(origin, Fx.Palette.LIGHTNING.primary(), 0.7F);
                    SpellKit.sound(level, origin, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 1.9F);
                }
                return;
            }
            chain.hit.add(next.getUUID());
            Vec3 to = center(next);
            zap(fx, origin, to, 0.3F);
            fx.flash(origin, Fx.Palette.LIGHTNING.highlight(), 1.4F, 4);
            fx.burst(to, Fx.Palette.LIGHTNING.primary(), 1.0F);
            fx.shockwave(to.subtract(0.0D, next.getBbHeight() * 0.4D, 0.0D), Fx.Palette.LIGHTNING.deep(), 1.6F);
            for (int i = 0; i < 4; i++) {
                fx.bolt(to, to.add(Fx.randomDirection(level.getRandom()).scale(1.2D)), Fx.Palette.LIGHTNING.primary(), 0.1F, 4);
            }
            SpellCombat.damage(level, caster, next, SpellSchool.LIGHTNING, damage(spellLevel) * (1.0F + 0.08F * chain.hit.size()), shock(spellLevel));
            chain.from = to;
            SpellKit.sound(level, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7F, 1.6F + 0.08F * chain.hit.size());
            SpellKit.sound(level, to, SoundEvents.TRIDENT_THUNDER.value(), 0.3F, 2.0F);
        }
    }

    public static final class Stormcall extends Spell {
        public Stormcall() {
            super(Folio.id("stormcall"), Component.translatable("spell.lamplight.stormcall"),
                SpellSchool.LIGHTNING, 26, 0, 20 * 12, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.RAISE; }
        static double radius(final int level) { return tierD(level, 3.0, 3.5, 4.0, 4.5, 5.5); }
        static float damage(final int level) { return (float) tierD(level, 10.0, 13.0, 16.0, 20.0, 26.0); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            Vec3 aim = SpellCombat.aimPoint(level, caster, 32.0D);
            Vec3 ground = findGround(level, aim);
            double radius = radius(spellLevel);
            Fx fx = Fx.on(level);
            SpellKit.sound(level, ground, SoundEvents.BEACON_POWER_SELECT, 1.2F, 2.0F);
            SpellKit.sound(level, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.3F, 2.0F);

            fx.glyph(FxSprite.GLYPH_ARCANE, ground.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.LIGHTNING.primary(), (float) radius, 22);
            fx.ring(FxSprite.RING_THIN, ground.add(0.0D, 0.08D, 0.0D), UP, Fx.Palette.LIGHTNING.highlight(), (float) radius, 20);
            int[] age = {0};
            SpellKit.every(0, () -> {
                age[0]++;
                if (age[0] < 20) {
                    if (age[0] % 2 == 0) {
                        fx.aura(ground, radius, 3, Fx.Palette.LIGHTNING.highlight(), 0.3F, 0.12D);
                        Vec3 sky = ground.add(level.getRandom().nextGaussian() * radius * 0.5D, 28.0D, level.getRandom().nextGaussian() * radius * 0.5D);
                        fx.bolt(sky, sky.add(level.getRandom().nextGaussian() * 2.0D, -6.0D - level.getRandom().nextDouble() * 4.0D, 0.0D),
                            Fx.Palette.LIGHTNING.deep(), 0.12F, 3);
                    }
                    if (age[0] % 5 == 0) {
                        double shrink = radius * (1.0D - age[0] / 24.0D);
                        fx.ring(FxSprite.RING_THIN, ground.add(0.0D, 0.08D, 0.0D), UP, Fx.Palette.LIGHTNING.primary(), (float) shrink, 5);
                    }
                    return true;
                }
                strike(level, caster, ground, spellLevel, radius);
                return false;
            });
        }

        private static Vec3 findGround(final ServerLevel level, final Vec3 aim) {
            net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(aim);
            for (int i = 0; i < 6 && level.getBlockState(pos.below()).isAir(); i++) {
                pos = pos.below();
            }
            return new Vec3(aim.x, pos.getY(), aim.z);
        }

        private static void strike(final ServerLevel level, final Player caster, final Vec3 ground, final int spellLevel, final double radius) {
            Fx fx = Fx.on(level);
            HullFx.pillar(level, ground, 38.0F, (float) (0.25D + radius * 0.08D), 0xFFFFFF, 0x7FE8FF, 9, 40.0F);
            fx.bolt(ground.add(0.0D, 34.0D, 0.0D), ground, Fx.Palette.LIGHTNING.highlight(), 0.5F, 7);
            fx.flash(ground.add(0.0D, 0.5D, 0.0D), 0xFFFFFFFF, (float) radius * 2.2F, 7);
            fx.shockwave(ground.add(0.0D, 0.1D, 0.0D), Fx.Palette.LIGHTNING.primary(), (float) radius * 1.5F);
            level.sendParticles(new com.aura.lamplight.folio.particle.BlastwaveParticleOptions((float) radius * 0.9F),
                ground.x, ground.y + 0.1D, ground.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            fx.ring(FxSprite.RING_SOFT, ground.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.LIGHTNING.deep(), (float) radius, 10);
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2.0D / 9.0D + level.getRandom().nextDouble();
                fx.bolt(ground.add(0.0D, 0.2D, 0.0D), ground.add(Math.cos(a) * radius, 0.3D, Math.sin(a) * radius),
                    Fx.Palette.LIGHTNING.primary(), 0.12F, 6);
            }
            fx.sparks(ground.add(0.0D, 0.4D, 0.0D), 26, 0.5D, Fx.Palette.LIGHTNING.highlight(), 0.12F, 14);
            fx.tumble(FxSprite.STONE_CHIP, ground.add(0.0D, 0.2D, 0.0D), 0x4A4A55, 0.25F, 20, new Vec3(0.0D, 0.3D, 0.0D), 0.06F, false);
            for (LivingEntity target : SpellCombat.harmableNear(level, caster, ground, radius)) {
                double d = Math.sqrt(target.distanceToSqr(ground));
                float falloff = (float) (1.0D - 0.45D * Math.min(1.0D, d / radius));
                SpellCombat.damage(level, caster, target, SpellSchool.LIGHTNING, damage(spellLevel) * falloff, 3);
                SpellCombat.shove(target, ground, 0.7D, 0.35D);
            }
            SpellKit.sound(level, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0F, 0.9F);
            SpellKit.sound(level, ground, SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 1.1F);
        }
    }

    public static final class StaticField extends Spell {
        public StaticField() {
            super(Folio.id("static_field"), Component.translatable("spell.lamplight.static_field"),
                SpellSchool.LIGHTNING, 22, 0, 20 * 26, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.NOVA; }
        static int duration(final int level) { return tier(level, 20 * 8, 20 * 10, 20 * 12, 20 * 14, 20 * 18); }
        static double chain(final int level) { return tierD(level, 0.15, 0.25, 0.35, 0.45, 0.6); }
        static int shock(final int level) { return tier(level, 1, 2, 2, 3, 3); }
        static float damage(final int level) { return (float) tierD(level, 1.5, 2.0, 2.5, 3.5, 4.5); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            Fx fx = Fx.on(level);
            Vec3 feet = player.position().add(0.0D, 0.08D, 0.0D);
            fx.flash(player.position().add(0.0D, 1.0D, 0.0D), Fx.Palette.LIGHTNING.highlight(), 4.0F, 6);
            fx.shockwave(feet, Fx.Palette.LIGHTNING.primary(), 3.5F);
            fx.glyph(FxSprite.GLYPH_ARCANE, feet, UP, Fx.Palette.LIGHTNING.primary(), 1.8F, 24);
            SpellKit.sound(level, player, SoundEvents.BEACON_ACTIVATE, 1.0F, 2.0F);
            SpellKit.sound(level, player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.8F);

            TimedBuffs.start(player, this, spellLevel, duration(spellLevel), true, new TimedBuffs.Listener() {
                @Override
                public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                    if (p.tickCount % 3 == 0) {
                        double a = p.tickCount * 0.45D;
                        Vec3 at = p.position().add(Math.cos(a) * 0.7D, 0.2D + (p.tickCount % 24) / 24.0D * 1.6D, Math.sin(a) * 0.7D);
                        fx.sprite(FxSprite.SPARKLE, at, Fx.Palette.LIGHTNING.highlight(), 0.28F, 8, Vec3.ZERO, 0.0F);
                        if (level.getRandom().nextInt(6) == 0) {
                            fx.bolt(at, at.add(Fx.randomDirection(level.getRandom()).scale(0.6D)), Fx.Palette.LIGHTNING.primary(), 0.07F, 3);
                        }
                    }
                }

                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                    fx.burst(p.position().add(0.0D, 1.0D, 0.0D), Fx.Palette.LIGHTNING.primary(), 0.7F);
                    SpellKit.sound(level, p, SoundEvents.BEACON_DEACTIVATE, 0.6F, 2.0F);
                }
            });
        }

        static void retaliate(final ServerLevel level, final ServerPlayer player, final LivingEntity attacker) {
            int spellLevel = TimedBuffs.level(player, STATIC_FIELD);
            Fx fx = Fx.on(level);
            Vec3 from = player.position().add(0.0D, 1.1D, 0.0D);
            zap(fx, from, center(attacker), 0.22F);
            fx.burst(center(attacker), Fx.Palette.LIGHTNING.primary(), 0.8F);
            SpellCombat.damage(level, player, attacker, SpellSchool.LIGHTNING, damage(spellLevel), shock(spellLevel));
            SpellKit.sound(level, player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.9F);
            if (level.getRandom().nextDouble() < chain(spellLevel)) {
                List<LivingEntity> near = SpellCombat.harmableNear(level, player, center(attacker), 6.0D);
                near.remove(attacker);
                if (!near.isEmpty()) {
                    LivingEntity other = near.get(0);
                    zap(fx, center(attacker), center(other), 0.2F);
                    SpellCombat.damage(level, player, other, SpellSchool.LIGHTNING, damage(spellLevel) * 0.8F, shock(spellLevel));
                }
            }
        }
    }

    public static final class Shock extends Spell {
        static final net.minecraft.resources.Identifier SOURCE = Folio.id("shock");
        private static final int PHASE = 20;
        private static final Map<UUID, Integer> RUNS = new HashMap<>();
        private static int nextRun = 1;

        public Shock() {
            super(Folio.id("shock"), Component.translatable("spell.lamplight.shock"),
                SpellSchool.LIGHTNING, 18, 0, 20 * 18, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.PALM; }
        static int duration(final int level) { return tier(level, 20 * 6, 20 * 8, 20 * 10, 20 * 12, 20 * 16); }
        static double range(final int level) { return tierD(level, 20.0, 22.0, 24.0, 26.0, 30.0); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = SpellCombat.aimedEntity(level, caster, range(spellLevel), e -> SpellCombat.canHarm(caster, e));
            if (target == null) {
                SpellKit.fail(caster, "shock.no_target");
                return;
            }
            if (!com.aura.lamplight.arcanum.server.StunHandler.canStun(target)) {
                SpellKit.fail(caster, "shock.immune");
                return;
            }
            final int run = nextRun++;
            final UUID id = target.getUUID();
            RUNS.put(id, run);
            final int total = duration(spellLevel);
            final int[] age = {0};
            Fx fx = Fx.on(level);
            zap(fx, caster.getEyePosition().add(0.0D, -0.3D, 0.0D), center(target), 0.2F);
            fx.flash(center(target), Fx.Palette.LIGHTNING.highlight(), 3.0F, 5);
            SpellKit.sound(level, caster, SoundEvents.BEACON_ACTIVATE, 0.8F, 2.0F);

            SpellKit.every(0, () -> {
                if (!java.util.Objects.equals(RUNS.get(id), run)) {
                    return false;
                }
                if (target.isRemoved() || !target.isAlive() || age[0] >= total) {
                    RUNS.remove(id);
                    end(level, target);
                    return false;
                }
                int t = age[0]++;
                if (t % 10 == 0) {
                    com.aura.lamplight.folio.fx.SpellOutline.apply(target, SOURCE,
                        com.aura.lamplight.folio.fx.SpellOutline.SHOCK_BLUE, 30);
                }
                boolean stunSecond = (t / PHASE) % 2 == 1;
                if (t % PHASE == 0 && stunSecond) {
                    if (com.aura.lamplight.arcanum.server.StunHandler.stun(target, PHASE, SOURCE, true)) {
                        com.aura.lamplight.folio.fx.EntityFx.set(target, com.aura.lamplight.folio.fx.EntityFx.Kind.WHITEOUT,
                            SOURCE, 0xFFFFFFFF, PHASE);
                    }
                    zap(fx, center(target).add(0.0D, 4.0D, 0.0D), center(target), 0.26F);
                    fx.burst(center(target), Fx.Palette.LIGHTNING.highlight(), 1.0F);
                    fx.shockwave(target.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.LIGHTNING.primary(), 2.4F);
                    SpellKit.sound(level, target, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9F, 1.7F);
                    SpellKit.sound(level, target, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.9F);
                } else if (t % PHASE == 0 && t > 0) {
                    SpellKit.sound(level, target, SoundEvents.BEACON_DEACTIVATE, 0.4F, 2.0F);
                }
                if (t % 4 == 0) {
                    fx.sparks(center(target), stunSecond ? 4 : 2, 0.35D, Fx.Palette.LIGHTNING.highlight(), 0.07F, 7);
                    if (level.getRandom().nextInt(stunSecond ? 2 : 5) == 0) {
                        Vec3 c = center(target);
                        fx.bolt(c, c.add(Fx.randomDirection(level.getRandom()).scale(0.9D)), Fx.Palette.LIGHTNING.primary(), 0.06F, 3);
                    }
                }
                return true;
            });
        }

        private static void end(final ServerLevel level, final LivingEntity target) {
            com.aura.lamplight.arcanum.server.StunHandler.release(target, SOURCE);
            com.aura.lamplight.folio.fx.EntityFx.clearAll(target, SOURCE);
            Fx.on(level).burst(center(target), Fx.Palette.LIGHTNING.primary(), 0.7F);
            SpellKit.sound(level, target, SoundEvents.BEACON_DEACTIVATE, 0.6F, 2.0F);
        }
    }
}
