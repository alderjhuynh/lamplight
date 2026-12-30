package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.particle.GroundWaveParticleOptions;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Abilities;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

@SuppressWarnings("all")
public final class WindSpells {
    private WindSpells() {}

    public static final Spell COUNTER_STANCE = Spells.register(new CounterStance());
    public static final Spell SKYSTEP = Spells.register(new Skystep());
    public static final Spell METEOR_FIST = Spells.register(new MeteorFist());
    public static final Spell TAILWIND = Spells.register(new Tailwind());
    public static final Spell WINDBORNE = Spells.register(new Windborne());
    public static final Spell SLIPSTREAM = Spells.register(new SlipstreamSpell());
    public static final Spell PHANTOM_SLASH = Spells.register(new PhantomSlashSpell());
    public static final Spell GALE_WHEEL = Spells.register(new GaleWheelSpell());

    public static void init() {
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static boolean bareHanded(final Player player) {
        return player.getMainHandItem().isEmpty();
    }

    private static boolean requireBareHand(final Player player) {
        if (!bareHanded(player)) {
            SpellKit.fail(player, "wind.empty_hand");
            return false;
        }
        return true;
    }

    static void graceFall(final ServerPlayer player, final int ticks) {
        FALL_GRACE.merge(player.getUUID(), player.level().getGameTime() + ticks, Math::max);
    }

    private static final Map<UUID, Dive> DIVES = new HashMap<>();
    private static final Set<UUID> NO_FALL = new HashSet<>();
    private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();
    private static final Map<UUID, Long> FALL_GRACE = new HashMap<>();

    private static final class Flight {
        final boolean hadMayfly;
        final boolean wasFlying;
        final float flyingSpeed;
        Vec3 anchor;
        double speedBudget;
        double climbBudget;
        boolean animating;

        Flight(final Abilities abilities) {
            this.hadMayfly = abilities.mayfly;
            this.wasFlying = abilities.flying;
            this.flyingSpeed = abilities.getFlyingSpeed();
        }
    }

    private static final class Dive {
        double highestY;
        double startY;
        int ticks;
    }

    public static void registerHooks() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            DIVES.remove(id);
            NO_FALL.remove(id);
            Flight flight = FLIGHTS.remove(id);
            if (flight != null) {
                Windborne.restoreAbilities(handler.getPlayer(), flight);
            }
            FALL_GRACE.remove(id);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Windborne.onJoin(handler.getPlayer()));
        DamageEffectHooks.registerModifier((level, target, source, damage) -> {
            if (target instanceof ServerPlayer player && source.is(DamageTypeTags.IS_FALL)
                && (NO_FALL.contains(player.getUUID()) || DIVES.containsKey(player.getUUID())
                || TimedBuffs.active(player, SKYSTEP) || Windborne.hasFallProtection(player))) {
                return 0.0F;
            }
            return damage;
        });
        DamageEffectHooks.registerInterceptor((level, target, source, damage) -> {
            if (!(target instanceof ServerPlayer player) || !TimedBuffs.active(player, COUNTER_STANCE)
                || !bareHanded(player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return false;
            }
            boolean melee = DamageEffectHooks.isMelee(source);
            boolean projectile = source.getDirectEntity() instanceof Projectile;
            if (!melee && !projectile) {
                return false;
            }
            CounterStance.parry(level, player, source);
            return true;
        });
    }

    public static final class CounterStance extends Spell {
        public CounterStance() {
            super(Folio.id("counter_stance"), Component.translatable("spell.lamplight.counter_stance"),
                SpellSchool.WIND, 16, 0, 20 * 10, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.GUARD; }
        static int window(final int level) { return tier(level, 40, 50, 60, 80, 100); }
        static int swirl(final int level) { return tier(level, 2, 3, 3, 4, 5); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player) || !requireBareHand(player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            Fx fx = Fx.on(level);
            fx.ring(FxSprite.RING_SOFT, player.position().add(0.0D, 1.0D, 0.0D), player.getViewVector(1.0F), Fx.Palette.WIND.primary(), 2.0F, 8);
            SpellKit.sound(level, player, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.8F, 1.8F);
            TimedBuffs.start(player, this, spellLevel, window(spellLevel), false, new TimedBuffs.Listener() {
                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                    if (expired) {
                        fx.ring(FxSprite.RING_THIN, p.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.WIND.deep(), 1.4F, 6);
                        SpellKit.sound(level, p, SoundEvents.WIND_CHARGE_THROW, 0.4F, 0.6F);
                    }
                }
            });
        }

        static void parry(final ServerLevel level, final ServerPlayer player, final DamageSource source) {
            int spellLevel = TimedBuffs.level(player, COUNTER_STANCE);
            TimedBuffs.end(player, COUNTER_STANCE);
            com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id("counter_parry"));
            Fx fx = Fx.on(level);
            Vec3 chest = player.position().add(0.0D, 1.1D, 0.0D);
            Vec3 view = player.getViewVector(1.0F);
            Vec3 at = chest.add(view.scale(0.9D));
            fx.flash(at, Fx.Palette.WIND.highlight(), 3.0F, 5);
            fx.ring(FxSprite.RING_THIN, at, view, 0xFFFFFFFF, 3.2F, 9);
            fx.ring(FxSprite.RING_SOFT, at, view, Fx.Palette.WIND.primary(), 4.2F, 12);
            fx.shockwave(player.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.WIND.primary(), 4.0F);
            fx.sparks(at, 18, 0.5D, Fx.Palette.WIND.highlight(), 0.1F, 10);
            SchoolEffects.grant(SchoolStatus.SWIRL, player, player, swirl(spellLevel));
            if (source.getDirectEntity() instanceof Projectile projectile) {
                projectile.discard();
            }
            if (source.getEntity() instanceof LivingEntity attacker && attacker != player) {
                SpellCombat.shove(attacker, player.position(), 1.6D, 0.5D);
                SpellCombat.damage(level, player, attacker, SpellSchool.WIND, 0.0F + 1.0F, 0);
                fx.burst(attacker.getBoundingBox().getCenter(), Fx.Palette.WIND.highlight(), 1.0F);
                fx.beam(FxSprite.BEAM_SOFT, at, attacker.getBoundingBox().getCenter(), Fx.Palette.WIND.highlight(), 0.3F, 5);
            }
            SpellKit.sound(level, player, SoundEvents.SHIELD_BLOCK.value(), 1.0F, 1.6F);
            SpellKit.sound(level, player, SoundEvents.WIND_CHARGE_BURST.value(), 1.3F, 1.2F);
            SpellKit.sound(level, player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.7F);
        }
    }

    public static final class Skystep extends MultiCastSpell {
        public Skystep() {
            super(Folio.id("skystep"), Component.translatable("spell.lamplight.skystep"),
                SpellSchool.WIND, 14, 20 * 12, true, 3, 20 * 4);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.LAUNCH; }
        @Override public int casts(final int level) { return tier(level, 3, 3, 4, 4, 5); }
        static double power(final int level) { return tierD(level, 0.85, 1.0, 1.15, 1.3, 1.5); }

        @Override
        public void castAt(final ServerLevel level, final Player caster, final ItemStack source, final int index) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(source);
            Vec3 view = player.getViewVector(1.0F);
            Vec3 flat = new Vec3(view.x, 0.0D, view.z);
            flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
            double power = power(spellLevel);
            Vec3 velocity = flat.scale(power).add(0.0D, 0.28D + Math.max(0.0D, view.y) * 0.4D, 0.0D);
            com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id("skystep"));
            Vec3 feet = player.position();
            player.setDeltaMovement(velocity);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            TimedBuffs.start(player, this, spellLevel, 20 * 5, false, null);

            Fx fx = Fx.on(level);
            fx.ring(FxSprite.RING_SOFT, feet.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.WIND.highlight(), 2.6F, 9);
            fx.ring(FxSprite.RING_THIN, feet.add(0.0D, 0.2D, 0.0D), UP, Fx.Palette.WIND.primary(), 1.6F, 7);
            fx.glyph(FxSprite.VORTEX, feet.add(0.0D, 0.05D, 0.0D), UP, Fx.Palette.WIND.primary(), 1.8F, 10);
            for (int i = 0; i < 4; i++) {
                fx.puff(feet.add(0.0D, 0.15D, 0.0D), 0xF2FBFF, 1.1F, 14, Fx.randomDirection(level.getRandom()).scale(0.08D).add(flat.scale(-0.06D)), false);
            }
            for (int i = 0; i < 5; i++) {
                Vec3 at = feet.add(0.0D, 0.9D, 0.0D).add(Fx.randomDirection(level.getRandom()).scale(0.4D));
                fx.streak(at, flat.scale(-0.4D), Fx.Palette.WIND.highlight(), 0.2F, 8);
            }
            fx.tumble(FxSprite.FEATHER, feet.add(0.0D, 0.3D, 0.0D), Fx.Palette.WIND.highlight(), 0.3F, 20, Vec3.ZERO, 0.02F, false);
            SpellKit.sound(level, feet, SoundEvents.BREEZE_JUMP, 1.0F, 1.0F + index * 0.1F);
            SpellKit.sound(level, feet, SoundEvents.WIND_CHARGE_BURST.value(), 1.0F, 1.3F + index * 0.1F);
            SpellKit.sound(level, feet, SoundEvents.ELYTRA_FLYING, 0.5F, 1.8F);
        }
    }

    public static final class MeteorFist extends Spell {
        public MeteorFist() {
            super(Folio.id("meteor_fist"), Component.translatable("spell.lamplight.meteor_fist"),
                SpellSchool.WIND, 20, 0, 20 * 14, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.DIVE; }
        static float cap(final int level) { return (float) tierD(level, 16.0, 22.0, 30.0, 40.0, 54.0); }
        static double radius(final int level) { return tierD(level, 3.0, 3.5, 4.0, 4.5, 5.5); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player) || !requireBareHand(player)) {
                return;
            }
            if (player.onGround() || player.isInWater() || player.isFallFlying()) {
                SpellKit.fail(player, "meteor_fist.grounded");
                return;
            }
            int spellLevel = levelOf(sourceItem);
            Dive dive = new Dive();
            dive.highestY = player.getY();
            dive.startY = player.getY();
            DIVES.put(player.getUUID(), dive);
            PlayerAnimationTracker.hold(player, Puppeteer.id("cast_meteor_fist_hold"));
            Fx fx = Fx.on(level);
            fx.flash(player.position().add(0.0D, 1.0D, 0.0D), Fx.Palette.WIND.highlight(), 3.0F, 5);
            SpellKit.sound(level, player, SoundEvents.BREEZE_LAND, 1.0F, 0.6F);
            SpellKit.sound(level, player, SoundEvents.WIND_CHARGE_BURST.value(), 1.0F, 0.6F);
            SpellKit.every(0, () -> {
                if (DIVES.get(player.getUUID()) != dive || !player.isAlive() || player.isRemoved() || ++dive.ticks > 20 * 8) {
                    DIVES.remove(player.getUUID(), dive);
                    PlayerAnimationTracker.release(player, Puppeteer.id("cast_meteor_fist_hold"));
                    return false;
                }
                dive.highestY = Math.max(dive.highestY, player.getY());
                Vec3 v = player.getDeltaMovement();
                if (player.onGround() || player.isInWater()) {
                    DIVES.remove(player.getUUID(), dive);
                    PlayerAnimationTracker.release(player, Puppeteer.id("cast_meteor_fist_hold"));
                    PlayerAnimationTracker.playOnce(player, Puppeteer.id("cast_meteor_fist_land"));
                    land(level, player, dive, spellLevel);
                    return false;
                }
                player.setDeltaMovement(v.x * 0.5D, Math.min(v.y, -1.7D), v.z * 0.5D);
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                Vec3 p = player.position();
                fx.streak(p.add(0.0D, 2.2D, 0.0D), new Vec3(0.0D, 0.9D, 0.0D), Fx.Palette.WIND.highlight(), 0.3F, 6);
                fx.puff(p.add(0.0D, 1.6D, 0.0D), 0xF2FBFF, 1.0F, 10, new Vec3(0.0D, 0.15D, 0.0D), false);
                if (dive.ticks % 2 == 0) {
                    fx.ring(FxSprite.RING_THIN, p.add(0.0D, 1.2D, 0.0D), UP, Fx.Palette.WIND.primary(), 1.4F, 5);
                }
                return true;
            });
        }

        private static void land(final ServerLevel level, final ServerPlayer player, final Dive dive, final int spellLevel) {
            double height = Math.max(0.0D, dive.highestY - player.getY());
            if (height < 2.0D) {
                return;
            }
            float damage = Mth.clamp((float) height * 1.4F, 3.0F, cap(spellLevel));
            double radius = radius(spellLevel) + Math.min(2.0D, height * 0.05D);
            Vec3 at = player.position();
            for (LivingEntity target : SpellCombat.harmableNear(level, player, at, radius)) {
                double d = Math.sqrt(target.distanceToSqr(at));
                SpellCombat.damage(level, player, target, SpellSchool.WIND, damage * (float) (1.0D - 0.4D * Math.min(1.0D, d / radius)), 1);
                SpellCombat.shove(target, at, 1.0D, 0.6D);
            }
            Fx fx = Fx.on(level);
            fx.flash(at.add(0.0D, 0.4D, 0.0D), 0xFFFFFFFF, (float) radius * 2.0F, 6);
            fx.shockwave(at.add(0.0D, 0.1D, 0.0D), Fx.Palette.WIND.primary(), (float) radius * 1.8F);
            fx.ring(FxSprite.RING_THIN, at.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.WIND.highlight(), (float) radius * 1.4F, 10);
            fx.glyph(FxSprite.VORTEX, at.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.WIND.primary(), (float) radius, 16);
            level.sendParticles(new GroundWaveParticleOptions((float) radius, Fx.Palette.WIND.highlight() & 0xFFFFFF), at.x, at.y + 0.1D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2.0D / 12.0D;
                fx.puff(at.add(Math.cos(a) * 0.5D, 0.2D, Math.sin(a) * 0.5D), 0xD8D2C4, 1.6F, 22,
                    new Vec3(Math.cos(a) * 0.3D, 0.04D, Math.sin(a) * 0.3D), false);
            }
            fx.tumble(FxSprite.STONE_CHIP, at.add(0.0D, 0.3D, 0.0D), 0x8A8F96, 0.3F, 24, new Vec3(0.0D, 0.3D, 0.0D), 0.08F, false);
            SpellKit.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.8F, 0.9F);
            SpellKit.sound(level, at, SoundEvents.WIND_CHARGE_BURST.value(), 1.6F, 0.7F);
            SpellKit.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.3F);
        }
    }

    public static final class Tailwind extends Spell {
        public Tailwind() {
            super(Folio.id("tailwind"), Component.translatable("spell.lamplight.tailwind"),
                SpellSchool.WIND, 10, 0, 20 * 6, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.NOVA; }
        static int secondsPerStack(final int level) { return tier(level, 1, 1, 2, 2, 3); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            int stacks = SpellKit.consume(player, SchoolStatus.SWIRL);
            if (stacks == 0) {
                SpellKit.fail(player, "tailwind.no_swirl");
                return;
            }
            int ticks = stacks * secondsPerStack(spellLevel) * 20;
            FolioCastHandler.reduceCooldowns(player, SpellSchool.WIND, ticks);
            Fx fx = Fx.on(level);
            Vec3 mid = player.position().add(0.0D, 1.0D, 0.0D);
            for (int i = 0; i < 16 + stacks * 2; i++) {
                double a = i * 0.7D;
                double r = 2.6D - i * 0.1D;
                Vec3 at = mid.add(Math.cos(a) * Math.max(0.3D, r), (i - 8) * 0.07D, Math.sin(a) * Math.max(0.3D, r));
                Vec3 inward = mid.subtract(at).normalize().scale(0.13D);
                fx.streak(at, inward.add(-Math.sin(a) * 0.1D, 0.0D, Math.cos(a) * 0.1D), Fx.Palette.WIND.highlight(), 0.22F, 12);
            }
            fx.flash(mid, Fx.Palette.WIND.highlight(), 3.5F, 6);
            fx.shockwave(player.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.WIND.primary(), 4.0F);
            fx.ring(FxSprite.RING_THIN, player.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.WIND.highlight(), 2.4F, 12);
            fx.glyph(FxSprite.VORTEX, player.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.WIND.primary(), 2.0F, 20);
            SpellKit.sound(level, player, SoundEvents.BREEZE_IDLE_GROUND, 1.2F, 1.4F);
            SpellKit.sound(level, player, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.0F, 1.6F);
            SpellKit.sound(level, player, SoundEvents.ENDER_EYE_DEATH, 0.8F, 1.8F);
        }
    }

    public static final class Windborne extends ChanneledSpell {
        private static final int FALL_GRACE_TICKS = 20 * 5;
        private static final Identifier ANIMATION = Puppeteer.id("windborne_flight");
        private static final Identifier JUMP_ANIMATION = Puppeteer.id("jumping");
        private static final String FLYING_TAG = "lamplight_windborne";

        private static final double CLIMB_PER_SPEED = 7.5D;
        private static final double CLIMB_RATIO = 1.25D;
        public static final float HORIZONTAL_SCALE = 0.55F;
        private static final double TOLERANCE = 1.15D;
        private static final int BURST_TICKS = 10;

        public Windborne() {
            super(Folio.id("windborne"), Component.translatable("spell.lamplight.windborne"),
                SpellSchool.WIND, 16, 0.4D, 20 * 24, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SPREAD; }
        @Override public int maxChannelTicks(final int level) { return tier(level, 20 * 8, 20 * 12, 20 * 18, 20 * 24, 20 * 32); }
        @Override public double manaPerTick(final int level) { return tierD(level, 0.5D, 0.42D, 0.35D, 0.3D, 0.25D); }

        static double speedCap(final int level) { return tierD(level, 0.12D, 0.13D, 0.14D, 0.15D, 0.16D); }
        static double climbCap(final int level) { return speedCap(level) * CLIMB_RATIO; }
        static float flightSpeed(final int level) { return (float) (climbCap(level) / CLIMB_PER_SPEED); }

        @Override
        public int cooldownTicks(final int level, final int activeTicks) {
            return Math.min(cooldownTicks(level), 20 * 3 + activeTicks);
        }

        static boolean hasFallProtection(final ServerPlayer player) {
            if (FLIGHTS.containsKey(player.getUUID())) {
                return true;
            }
            Long until = FALL_GRACE.get(player.getUUID());
            if (until == null) {
                return false;
            }
            if (player.level().getGameTime() >= until) {
                FALL_GRACE.remove(player.getUUID());
                return false;
            }
            return true;
        }

        public static void onTeleport(final ServerPlayer player) {
            Flight flight = FLIGHTS.get(player.getUUID());
            if (flight != null) {
                flight.anchor = player.position();
            }
        }

        static void onJoin(final ServerPlayer player) {
            if (!player.entityTags().contains(FLYING_TAG)) {
                return;
            }
            player.removeTag(FLYING_TAG);
            Abilities abilities = player.getAbilities();
            if (!player.isCreative() && !player.isSpectator()) {
                abilities.mayfly = false;
                abilities.flying = false;
            }
            abilities.setFlyingSpeed(0.05F);
            player.onUpdateAbilities();
            FALL_GRACE.put(player.getUUID(), player.level().getGameTime() + FALL_GRACE_TICKS);
        }

        static void restoreAbilities(final ServerPlayer player, final Flight flight) {
            Abilities abilities = player.getAbilities();
            abilities.setFlyingSpeed(flight.flyingSpeed);
            if (!player.isCreative() && !player.isSpectator()) {
                if (!flight.hadMayfly) {
                    abilities.mayfly = false;
                    abilities.flying = false;
                } else if (!flight.wasFlying) {
                    abilities.flying = false;
                }
            }
            player.onUpdateAbilities();
        }

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            if (player.isPassenger() || player.isFallFlying() || player.isSleeping()) {
                SpellKit.fail(player, "windborne.cannot");
                return;
            }
            Abilities abilities = player.getAbilities();
            Flight flight = new Flight(abilities);
            flight.anchor = player.position();
            flight.speedBudget = speedCap(spellLevel) * TOLERANCE * BURST_TICKS;
            flight.climbBudget = climbCap(spellLevel) * TOLERANCE * BURST_TICKS;
            FLIGHTS.put(player.getUUID(), flight);
            FALL_GRACE.remove(player.getUUID());
            player.addTag(FLYING_TAG);
            abilities.mayfly = true;
            abilities.flying = true;
            abilities.setFlyingSpeed(flightSpeed(spellLevel));
            player.onUpdateAbilities();

            player.setDeltaMovement(0.0D, Math.max(player.getDeltaMovement().y, 0.55D), 0.0D);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;

            Vec3 feet = player.position();
            cloudRing(level, feet.add(0.0D, 0.1D, 0.0D), 0.5D, 24, 0.22D);
            cloudRing(level, feet.add(0.0D, 0.15D, 0.0D), 0.3D, 16, 0.12D);
            level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.2D, feet.z, 12, 0.3D, 0.1D, 0.3D, 0.04D);
            SpellKit.sound(level, feet, SoundEvents.BREEZE_JUMP, 1.0F, 1.2F);
            SpellKit.sound(level, feet, SoundEvents.WIND_CHARGE_BURST.value(), 1.0F, 1.1F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            if (!(caster instanceof ServerPlayer player)) {
                return false;
            }
            Flight flight = FLIGHTS.get(player.getUUID());
            if (flight == null || player.isPassenger() || player.isFallFlying() || player.isSleeping()) {
                return false;
            }
            Abilities abilities = player.getAbilities();
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                abilities.setFlyingSpeed(flightSpeed(spellLevel));
                player.onUpdateAbilities();
            }
            limitSpeed(player, flight, spellLevel);

            boolean airborne = abilities.flying && !player.onGround();
            if (airborne != flight.animating) {
                flight.animating = airborne;
                if (airborne) {
                    PlayerAnimationTracker.release(player, JUMP_ANIMATION);
                    PlayerAnimationTracker.hold(player, ANIMATION);
                } else {
                    PlayerAnimationTracker.release(player, ANIMATION);
                }
            }

            if (abilities.flying) {
                player.fallDistance = 0.0F;
            }
            if (airborne) {
                Vec3 under = player.position().add(0.0D, -0.1D, 0.0D);
                if (heldTicks % 2 == 0) {
                    level.sendParticles(ParticleTypes.CLOUD, under.x, under.y, under.z, 2, 0.2D, 0.05D, 0.2D, 0.01D);
                }
                if (heldTicks % 12 == 0) {
                    cloudRing(level, under, 0.6D, 20, 0.08D);
                }
                if (heldTicks % 40 == 0) {
                    SpellKit.sound(level, under, SoundEvents.ELYTRA_FLYING, 0.35F, 1.7F);
                }
            }
            return true;
        }

        private static void limitSpeed(final ServerPlayer player, final Flight flight, final int spellLevel) {
            double speedRate = speedCap(spellLevel) * TOLERANCE;
            double climbRate = climbCap(spellLevel) * TOLERANCE;
            Vec3 now = player.position();
            if (!player.getAbilities().flying) {
                flight.anchor = now;
                return;
            }
            double moved = Math.hypot(now.x - flight.anchor.x, now.z - flight.anchor.z);
            double climbed = Math.max(0.0D, now.y - flight.anchor.y);
            flight.speedBudget = Math.min(speedRate * BURST_TICKS, flight.speedBudget + speedRate) - moved;
            flight.climbBudget = Math.min(climbRate * BURST_TICKS, flight.climbBudget + climbRate) - climbed;
            if (flight.speedBudget >= 0.0D && flight.climbBudget >= 0.0D) {
                flight.anchor = now;
                return;
            }
            flight.speedBudget = Math.max(0.0D, flight.speedBudget);
            flight.climbBudget = Math.max(0.0D, flight.climbBudget);
            player.connection.teleport(new PositionMoveRotation(flight.anchor, Vec3.ZERO, 0.0F, 0.0F), Relative.ROTATION);
        }

        private static void cloudRing(final ServerLevel level, final Vec3 center, final double radius, final int count, final double speed) {
            for (int i = 0; i < count; i++) {
                double a = i * Math.PI * 2.0D / count;
                double cos = Math.cos(a);
                double sin = Math.sin(a);
                level.sendParticles(ParticleTypes.CLOUD, center.x + cos * radius, center.y, center.z + sin * radius,
                    0, cos, 0.0D, sin, speed);
            }
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            Flight flight = FLIGHTS.remove(caster.getUUID());
            if (flight == null || !(caster instanceof ServerPlayer player)) {
                return;
            }
            player.removeTag(FLYING_TAG);
            restoreAbilities(player, flight);
            PlayerAnimationTracker.release(player, ANIMATION);

            FALL_GRACE.put(player.getUUID(), level.getGameTime() + FALL_GRACE_TICKS);
            player.fallDistance = 0.0F;

            Vec3 feet = player.position();
            cloudRing(level, feet.add(0.0D, -0.1D, 0.0D), 0.4D, 20, 0.14D);
            SpellKit.sound(level, feet, SoundEvents.WIND_CHARGE_THROW, 0.8F, 0.7F);
        }
    }
}
