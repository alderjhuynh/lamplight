package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.entity.BloodThrallEntity;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.folio.fx.SpellOutline;
import com.aura.lamplight.folio.fx.HullFx;
import com.aura.lamplight.folio.holy.HolyHealing;
import com.aura.lamplight.folio.particle.BlastwaveParticleOptions;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

@SuppressWarnings("all")
public final class BloodSpells {
    private BloodSpells() {}

    public static final Spell COMMUNION = Spells.register(new Communion());
    public static final Spell SIPHON_LINK = Spells.register(new SiphonLink());
    public static final Spell SCARLET_RITE = Spells.register(new ScarletRite());
    public static final Spell BLOODBOUND_THRALL = Spells.register(new BloodboundThrall());
    public static final Spell CRIMSON_HARVEST = Spells.register(new CrimsonHarvest());
    public static final Spell VEIN_BURST = Spells.register(new VeinBurst());
    public static final Spell RETRIBUTION = Spells.register(new Retribution());
    public static final Spell BLOODHOUND = Spells.register(new BloodhoundSpell());

    public static void init() {
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final int RED = Fx.Palette.BLOOD.primary();
    private static final int BRIGHT = Fx.Palette.BLOOD.highlight();
    private static final int DEEP = Fx.Palette.BLOOD.deep();

    public static void registerHooks() {
        BloodhoundSpell.registerHooks();
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            LINKS.remove(id);
            SIGILS.remove(id);
            THRALLS.remove(id);
            Retribution.CHARGED.remove(id);
        });
        DamageEffectHooks.registerModifier(BloodSpells::shareWithThrall);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            Retribution.onDamageTaken(entity, damageTaken);
            if (damageTaken > 0.0F && entity.level() instanceof ServerLevel level) {
                Retribution.onDamageDealt(level, entity, source);
            }
        });
    }

    static float pay(final ServerLevel level, final Player caster, final float amount) {
        float paid = Math.max(0.0F, Math.min(amount, caster.getHealth() - 1.0F));
        if (paid <= 0.0F) {
            return 0.0F;
        }
        caster.setHealth(caster.getHealth() - paid);
        level.broadcastEntityEvent(caster, (byte) 2);
        Fx fx = Fx.on(level);
        Vec3 c = center(caster);
        for (int i = 0; i < 6; i++) {
            fx.sprite(FxSprite.DROP, c.add(Fx.randomDirection(level.getRandom()).scale(0.3D)), RED, 0.22F, 16,
                Fx.randomDirection(level.getRandom()).scale(0.08D).add(0.0D, 0.04D, 0.0D), 0.0F);
        }
        return paid;
    }

    private static Vec3 center(final LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    private static void ribbon(final ServerLevel level, final Vec3 from, final Vec3 to, final int age, final float size) {
        Fx fx = Fx.on(level);
        Vec3 delta = to.subtract(from);
        double len = delta.length();
        int motes = Mth.clamp((int) (len * 1.5D), 3, 24);
        for (int i = 0; i < motes; i++) {
            double t = ((i + (age % 10) / 10.0D) / motes);
            Vec3 p = from.lerp(to, t);
            double wave = Math.sin(t * Math.PI * 3.0D + age * 0.4D) * 0.25D * Math.sin(t * Math.PI);
            Vec3 side = delta.cross(UP).normalize();
            fx.glow(p.add(side.scale(wave)).add(0.0D, Math.sin(t * Math.PI) * 0.5D, 0.0D), i % 3 == 0 ? BRIGHT : RED, size, 4, Vec3.ZERO);
        }
    }

    public static final class Communion extends Spell {
        public Communion() {
            super(Folio.id("communion"), Component.translatable("spell.lamplight.communion"),
                SpellSchool.BLOOD, 16, 0, 20 * 14, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.BLESS; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.help(range(level)); }
        static double range(final int level) { return tierD(level, 8.0, 12.0, 16.0, 22.0, 30.0); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity ally = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            if (ally == null) {
                SpellKit.fail(caster, "communion.no_ally");
                return;
            }
            float totalMax = caster.getMaxHealth() + ally.getMaxHealth();
            float pct = (caster.getHealth() + ally.getHealth()) / totalMax;
            float casterTarget = Math.max(1.0F, pct * caster.getMaxHealth());
            float allyTarget = Math.min(ally.getMaxHealth(), pct * ally.getMaxHealth() + (pct * caster.getMaxHealth() - casterTarget));
            float allyDelta = allyTarget - ally.getHealth();
            if (Math.abs(allyDelta) < 0.5F) {
                SpellKit.fail(caster, "communion.equal");
                return;
            }
            boolean giving = allyDelta > 0.0F;
            Vec3 from = giving ? center(caster) : center(ally);
            Vec3 to = giving ? center(ally) : center(caster);
            if (giving) {
                caster.setHealth(casterTarget);
                HolyHealing.heal(caster, ally, allyDelta);
            } else {
                ally.setHealth(Math.max(1.0F, allyTarget));
                caster.setHealth(Math.min(caster.getMaxHealth(), casterTarget));
            }
            level.broadcastEntityEvent(giving ? caster : ally, (byte) 2);
            Fx fx = Fx.on(level);
            fx.beam(FxSprite.BEAM_SOFT, from, to, RED, 0.3F, 8);
            for (int a = 0; a < 3; a++) {
                ribbon(level, from, to, a * 3, 0.35F);
            }
            fx.flash(center(caster), BRIGHT, 2.5F, 5);
            fx.flash(center(ally), BRIGHT, 2.5F, 5);
            fx.ring(FxSprite.RING_RUNIC, caster.position().add(0.0D, 0.1D, 0.0D), UP, RED, 1.8F, 12);
            fx.ring(FxSprite.RING_RUNIC, ally.position().add(0.0D, 0.1D, 0.0D), UP, RED, 1.8F, 12);
            SpellKit.sound(level, center(ally), SoundEvents.SCULK_CATALYST_BLOOM, 1.0F, 1.2F);
            SpellKit.sound(level, center(caster), SoundEvents.WARDEN_HEARTBEAT, 1.0F, 1.0F);
        }
    }

    private static final Map<UUID, UUID> LINKS = new HashMap<>();

    public static final class SiphonLink extends ChanneledSpell {
        public SiphonLink() {
            super(Folio.id("siphon_link"), Component.translatable("spell.lamplight.siphon_link"),
                SpellSchool.BLOOD, 20, 0.7D, 20 * 14, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SPREAD; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(range(level)); }
        @Override public int maxChannelTicks(final int level) { return tier(level, 100, 120, 140, 160, 200); }
        static double range(final int level) { return tierD(level, 10.0, 12.0, 14.0, 16.0, 20.0); }
        static float drain(final int level) { return (float) tierD(level, 1.0, 1.4, 1.8, 2.4, 3.2); }

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            if (target == null) {
                SpellKit.fail(caster, "siphon.no_target");
                return;
            }
            LINKS.put(caster.getUUID(), target.getUUID());
            Fx fx = Fx.on(level);
            fx.flash(center(target), BRIGHT, 2.5F, 5);
            fx.glyph(FxSprite.RING_RUNIC, target.position().add(0.0D, 0.06D, 0.0D), UP, RED, 1.6F, 20);
            SchoolEffects.grant(SchoolStatus.BLEED, target, caster, 1);
            SpellKit.sound(level, center(target), SoundEvents.WARDEN_HEARTBEAT, 1.2F, 0.8F);
            SpellKit.sound(level, center(target), SoundEvents.SCULK_CATALYST_BLOOM, 1.0F, 0.7F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            UUID id = LINKS.get(caster.getUUID());
            if (id == null || !(level.getEntity(id) instanceof LivingEntity target) || !target.isAlive()
                || target.distanceTo(caster) > range(spellLevel) * 1.4D) {
                return false;
            }
            Fx fx = Fx.on(level);
            LivingEntity receiver = caster;
            float lowest = caster.getHealth() / caster.getMaxHealth();
            boolean anyHurt = lowest < 1.0F;
            for (LivingEntity ally : SpellCombat.friendliesNear(level, caster, caster.position(), range(spellLevel))) {
                float pct = ally.getHealth() / ally.getMaxHealth();
                if (pct < lowest || (!anyHurt && pct < 1.0F)) {
                    receiver = ally;
                    lowest = pct;
                    anyHurt = true;
                }
            }
            Vec3 from = center(target);
            Vec3 to = center(receiver).add(0.0D, 0.2D, 0.0D);
            ribbon(level, from, to, heldTicks, 0.28F);
            if (heldTicks % 20 == 0) {
                SchoolEffects.grant(SchoolStatus.BLEED, target, caster, 1);
                fx.ring(FxSprite.RING_THIN, target.position().add(0.0D, 0.1D, 0.0D), UP, RED, 1.4F, 8);
            }
            if (heldTicks % 10 == 5) {
                float amount = drain(spellLevel) * 0.5F;
                SpellCombat.damage(level, caster, target, SpellSchool.BLOOD, amount, 0);
                float healed = HolyHealing.heal(caster, receiver, amount * 0.9F);
                fx.sprite(FxSprite.DROP, from, BRIGHT, 0.3F, 12, to.subtract(from).normalize().scale(0.25D), 0.0F);
                if (healed > 0.0F) {
                    fx.burst(to, RED, 0.5F);
                }
                SpellKit.sound(level, center(target), SoundEvents.WARDEN_HEARTBEAT, 0.5F, 1.0F + level.getRandom().nextFloat() * 0.4F);
            }
            return true;
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            UUID id = LINKS.remove(caster.getUUID());
            if (id != null && level.getEntity(id) instanceof LivingEntity target) {
                Fx.on(level).burst(center(target), DEEP, 1.2F);
                SpellKit.sound(level, center(target), SoundEvents.SCULK_CATALYST_BLOOM, 0.8F, 0.6F);
            }
        }
    }

    private static final class Sigil {
        final Vec3 pos;
        final float paid;
        final long expires;
        boolean pulsed;

        Sigil(final Vec3 pos, final float paid, final long expires) {
            this.pos = pos;
            this.paid = paid;
            this.expires = expires;
        }
    }

    private static final Map<UUID, Sigil> SIGILS = new HashMap<>();

    public static final class ScarletRite extends MultiCastSpell {
        public ScarletRite() {
            super(Folio.id("scarlet_rite"), Component.translatable("spell.lamplight.scarlet_rite"),
                SpellSchool.BLOOD, 22, 20 * 20, true, 3, 20 * 25);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SIGIL; }
        @Override public int casts(final int level) { return tier(level, 2, 2, 3, 3, 3); }
        static float cost(final int level) { return (float) tierD(level, 4.0, 5.0, 6.0, 7.0, 8.0); }
        static float ratio(final int level) { return (float) tierD(level, 1.5, 1.7, 1.9, 2.2, 2.6); }
        static double radius(final int level) { return tierD(level, 5.0, 5.5, 6.0, 7.0, 8.0); }

        @Override
        public void castAt(final ServerLevel level, final Player caster, final ItemStack source, final int index) {
            int spellLevel = levelOf(source);
            Fx fx = Fx.on(level);
            if (index == 0) {
                float paid = pay(level, caster, cost(spellLevel));
                if (paid < 1.0F) {
                    SpellKit.fail(caster, "rite.too_weak");
                    return;
                }
                Vec3 pos = caster.position();
                Sigil sigil = new Sigil(pos, paid, level.getGameTime() + 20 * 25);
                SIGILS.put(caster.getUUID(), sigil);
                fx.glyph(FxSprite.GLYPH_ARCANE, pos.add(0.0D, 0.06D, 0.0D), UP, RED, (float) radius(spellLevel), 40);
                fx.glyph(FxSprite.RING_RUNIC, pos.add(0.0D, 0.07D, 0.0D), UP, DEEP, (float) radius(spellLevel) * 0.7F, 40);
                fx.shockwave(pos.add(0.0D, 0.1D, 0.0D), DEEP, (float) radius(spellLevel) * 1.2F);
                SpellKit.sound(level, pos, SoundEvents.SCULK_CATALYST_BLOOM, 1.2F, 0.6F);
                SpellKit.sound(level, pos, SoundEvents.WARDEN_HEARTBEAT, 1.4F, 0.7F);
                UUID owner = caster.getUUID();
                SpellKit.every(10, () -> {
                    if (SIGILS.get(owner) != sigil || level.getGameTime() > sigil.expires) {
                        SIGILS.remove(owner, sigil);
                        return false;
                    }
                    fx.glyph(sigil.pulsed ? FxSprite.RING_RUNIC : FxSprite.GLYPH_ARCANE, sigil.pos.add(0.0D, 0.06D, 0.0D), UP,
                        sigil.pulsed ? BRIGHT : RED, (float) radius(spellLevel), 14);
                    fx.aura(sigil.pos, radius(spellLevel), 4, RED, 0.25F, 0.05D);
                    return true;
                });
                return;
            }
            Sigil sigil = SIGILS.get(caster.getUUID());
            if (sigil == null || level.getGameTime() > sigil.expires) {
                SIGILS.remove(caster.getUUID());
                SpellKit.fail(caster, "rite.no_sigil");
                return;
            }
            if (index == 1) {
                sigil.pulsed = true;
                float total = sigil.paid * ratio(spellLevel);
                int pulses = 3;
                for (int p = 0; p < pulses; p++) {
                    final int pulse = p;
                    SpellKit.later(p * 8, () -> {
                        List<LivingEntity> allies = SpellCombat.friendliesNear(level, caster, sigil.pos, radius(spellLevel));
                        if (!allies.contains(caster) && caster.position().distanceTo(sigil.pos) <= radius(spellLevel)) {
                            allies.add(caster);
                        }
                        if (allies.isEmpty()) {
                            return;
                        }
                        float each = total / pulses;
                        for (LivingEntity ally : allies) {
                            HolyHealing.heal(caster, ally, each);
                            fx.sprite(FxSprite.DROP, center(ally), BRIGHT, 0.3F, 16, new Vec3(0.0D, 0.1D, 0.0D), 0.0F);
                            fx.burst(center(ally), RED, 0.6F);
                        }
                        fx.shockwave(sigil.pos.add(0.0D, 0.1D, 0.0D), RED, (float) radius(spellLevel) * (0.8F + 0.3F * pulse));
                        fx.flash(sigil.pos.add(0.0D, 0.4D, 0.0D), BRIGHT, 3.0F, 5);
                        SpellKit.sound(level, sigil.pos, SoundEvents.WARDEN_HEARTBEAT, 1.5F, 0.8F + pulse * 0.2F);
                    });
                }
                HullFx.pillar(level, sigil.pos, 4.0F, 0.3F, 0xFFFFFF, RED, 24, 20.0F);
                level.sendParticles(new BlastwaveParticleOptions((float) radius(spellLevel) * 0.6F), sigil.pos.x, sigil.pos.y + 0.1D, sigil.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                return;
            }
            int purged = 0;
            for (LivingEntity ally : SpellCombat.friendliesNear(level, caster, sigil.pos, radius(spellLevel))) {
                purged += SpellKit.consume(ally, SchoolStatus.BLEED);
            }
            purged += SpellKit.consume(caster, SchoolStatus.BLEED);
            SIGILS.remove(caster.getUUID());
            fx.shockwave(sigil.pos.add(0.0D, 0.1D, 0.0D), 0xFFFFFF, (float) radius(spellLevel) * 1.4F);
            fx.glyph(FxSprite.RING_RUNIC, sigil.pos.add(0.0D, 0.07D, 0.0D), UP, 0xFFFFFF, (float) radius(spellLevel), 20);
            fx.column(sigil.pos, 3.0D, 0.6D, BRIGHT, 14);
            SpellKit.sound(level, sigil.pos, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.2F);
        }
    }

    private static final Map<UUID, UUID> THRALLS = new HashMap<>();

    private static float shareWithThrall(final ServerLevel level, final LivingEntity target, final net.minecraft.world.damagesource.DamageSource source, final float damage) {
        if (!(target instanceof Player player) || THRALLS.isEmpty() || damage <= 0.0F
            || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return damage;
        }
        UUID id = THRALLS.get(player.getUUID());
        if (id == null) {
            return damage;
        }
        if (!(level.getEntity(id) instanceof BloodThrallEntity thrall) || !thrall.isAlive()
            || thrall.distanceTo(player) > 24.0D || source.getEntity() == thrall) {
            return damage;
        }
        float shared = damage * BloodboundThrall.share(Math.max(1, thrallLevel(player)));
        thrall.hurtServer(level, source, shared);
        Fx fx = Fx.on(level);
        ribbon(level, center(player), center(thrall), 0, 0.3F);
        fx.burst(center(thrall), RED, 0.7F);
        return damage - shared;
    }

    private static final Map<UUID, Integer> THRALL_LEVELS = new HashMap<>();

    private static int thrallLevel(final Player player) {
        return THRALL_LEVELS.getOrDefault(player.getUUID(), 3);
    }

    public static final class BloodboundThrall extends Spell {
        public BloodboundThrall() {
            super(Folio.id("bloodbound_thrall"), Component.translatable("spell.lamplight.bloodbound_thrall"),
                SpellSchool.BLOOD, 28, 0, 20 * 20, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.RAISE; }
        static double health(final int level) { return tierD(level, 20.0, 30.0, 40.0, 60.0, 80.0); }
        static float share(final int level) { return (float) tierD(level, 0.30, 0.35, 0.40, 0.45, 0.50); }
        static float repairCost(final int level) { return (float) tierD(level, 6.0, 6.0, 7.0, 8.0, 8.0); }
        static final int LIFE = 20 * 60;

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            Fx fx = Fx.on(level);
            UUID existing = THRALLS.get(caster.getUUID());
            if (existing != null && level.getEntity(existing) instanceof BloodThrallEntity thrall && thrall.isAlive()) {
                float paid = pay(level, caster, repairCost(spellLevel));
                if (paid < 1.0F) {
                    SpellKit.fail(caster, "thrall.too_weak");
                    return;
                }
                thrall.heal(paid * 4.0F);
                thrall.extendLife(20 * 15, LIFE);
                THRALL_LEVELS.put(caster.getUUID(), spellLevel);
                fx.beam(FxSprite.BEAM_SOFT, center(caster), center(thrall), RED, 0.3F, 8);
                ribbon(level, center(caster), center(thrall), 0, 0.35F);
                fx.burst(center(thrall), BRIGHT, 1.4F);
                fx.ring(FxSprite.RING_RUNIC, thrall.position().add(0.0D, 0.1D, 0.0D), UP, RED, 1.6F, 12);
                SpellKit.sound(level, center(thrall), SoundEvents.SCULK_CATALYST_BLOOM, 1.0F, 0.9F);
                return;
            }
            BloodThrallEntity thrall = BloodThrallEntity.summonBound(level, caster, health(spellLevel), LIFE);
            THRALLS.put(caster.getUUID(), thrall.getUUID());
            THRALL_LEVELS.put(caster.getUUID(), spellLevel);
            Vec3 at = thrall.position();
            fx.glyph(FxSprite.GLYPH_ARCANE, at.add(0.0D, 0.06D, 0.0D), UP, RED, 2.2F, 30);
            fx.shockwave(at.add(0.0D, 0.1D, 0.0D), DEEP, 3.5F);
            HullFx.pillar(level, at, 4.5F, 0.4F, BRIGHT, DEEP, 16, 26.0F);
            level.sendParticles(new BlastwaveParticleOptions(2.6F), at.x, at.y + 0.1D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            SpellKit.sound(level, at, SoundEvents.WITHER_SPAWN, 0.5F, 1.8F);
            SpellKit.sound(level, at, SoundEvents.SCULK_CATALYST_BLOOM, 1.4F, 0.5F);
            UUID owner = caster.getUUID();
            UUID thrallId = thrall.getUUID();
            int[] age = {0};
            SpellKit.every(0, () -> {
                age[0]++;
                if (!(level.getEntity(thrallId) instanceof BloodThrallEntity t) || !t.isAlive()) {
                    THRALLS.remove(owner, thrallId);
                    return false;
                }
                if (!caster.isAlive() || caster.level() != level) {
                    THRALLS.remove(owner, thrallId);
                    return false;
                }
                if (age[0] % 3 == 0) {
                    ribbon(level, center(caster), center(t), age[0], 0.2F);
                }
                if (age[0] % 6 == 0) {
                    fx.sprite(FxSprite.DROP, t.position().add((level.getRandom().nextDouble() - 0.5D) * 0.6D, 1.6D, (level.getRandom().nextDouble() - 0.5D) * 0.6D),
                        RED, 0.2F, 14, new Vec3(0.0D, -0.02D, 0.0D), 0.0F);
                }
                return true;
            });
        }
    }

    public static final class CrimsonHarvest extends Spell {
        public CrimsonHarvest() {
            super(Folio.id("crimson_harvest"), Component.translatable("spell.lamplight.crimson_harvest"),
                SpellSchool.BLOOD, 30, 0, 20 * 18, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.NOVA; }
        static double radius(final int level) { return tierD(level, 7.0, 8.0, 10.0, 12.0, 14.0); }
        static float perStack(final int level) { return (float) tierD(level, 0.6, 0.8, 1.0, 1.3, 1.7); }
        static float healShare(final int level) { return (float) tierD(level, 0.45, 0.5, 0.55, 0.65, 0.8); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            Vec3 origin = caster.position();
            Fx fx = Fx.on(level);
            float drained = 0.0F;
            int victims = 0;
            List<LivingEntity> recipients = SpellCombat.friendliesNear(level, caster, origin, radius(spellLevel));
            if (!recipients.contains(caster)) {
                recipients.add(caster);
            }
            for (LivingEntity target : SpellCombat.harmableNear(level, caster, origin, radius(spellLevel))) {
                int stacks = SchoolEffects.stacks(target, SchoolStatus.BLEED);
                if (stacks <= 0) {
                    continue;
                }
                float amount = stacks * perStack(spellLevel);
                SpellCombat.damage(level, caster, target, SpellSchool.BLOOD, amount, 0);
                drained += amount;
                victims++;
                Vec3 from = center(target);
                for (LivingEntity r : recipients) {
                    ribbon(level, from, center(r), victims * 3, 0.3F);
                }
                fx.burst(from, RED, 0.8F + stacks * 0.1F);
                fx.sprite(FxSprite.SPLASH, from, BRIGHT, 1.2F, 8, Vec3.ZERO, 0.0F);
            }
            if (victims == 0) {
                SpellKit.fail(caster, "harvest.no_bleed");
                return;
            }
            float each = drained * healShare(spellLevel) / recipients.size();
            for (LivingEntity r : recipients) {
                if (HolyHealing.heal(caster, r, each) > 0.0F) {
                    fx.flash(center(r), BRIGHT, 2.0F, 5);
                }
            }
            fx.shockwave(origin.add(0.0D, 0.1D, 0.0D), RED, (float) radius(spellLevel) * 1.2F);
            fx.glyph(FxSprite.GLYPH_ARCANE, origin.add(0.0D, 0.06D, 0.0D), UP, RED, (float) radius(spellLevel) * 0.6F, 24);
            fx.ring(FxSprite.RING_RUNIC, origin.add(0.0D, 0.08D, 0.0D), UP, BRIGHT, (float) radius(spellLevel) * 0.5F, 14);
            level.sendParticles(new BlastwaveParticleOptions((float) radius(spellLevel) * 0.55F), origin.x, origin.y + 0.1D, origin.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            SpellKit.sound(level, origin, SoundEvents.WARDEN_HEARTBEAT, 1.6F, 0.6F);
            SpellKit.sound(level, origin, SoundEvents.SCULK_CATALYST_BLOOM, 1.4F, 0.8F);
            SpellKit.sound(level, origin, SoundEvents.TOTEM_USE, 0.3F, 0.6F);
        }
    }

    public static final class VeinBurst extends Spell {
        public VeinBurst() {
            super(Folio.id("vein_burst"), Component.translatable("spell.lamplight.vein_burst"),
                SpellSchool.BLOOD, 18, 0, 20 * 8, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.CLENCH; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(30.0D); }
        static float perStack(final int level) { return (float) tierD(level, 1.4, 1.8, 2.3, 2.9, 3.6); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            int stacks = target == null ? 0 : SpellKit.consume(target, SchoolStatus.BLEED);
            if (target == null || stacks == 0) {
                SpellKit.fail(caster, "vein_burst.no_bleed");
                return;
            }
            Vec3 c = center(target);
            SpellCombat.damage(level, caster, target, SpellSchool.BLOOD, perStack(spellLevel) * stacks, 0);
            Fx fx = Fx.on(level);
            float size = 0.8F + stacks * 0.15F;
            fx.burst(c, BRIGHT, size * 1.4F);
            fx.sprite(FxSprite.SPLASH, c, RED, size * 3.0F, 8, Vec3.ZERO, 0.0F);
            fx.ring(FxSprite.RING_THIN, c, caster.getViewVector(1.0F), RED, size * 1.8F, 8);
            fx.sparks(c, 12 + stacks * 3, 0.5D, RED, 0.12F, 16);
            for (int i = 0; i < 8 + stacks; i++) {
                fx.sprite(FxSprite.DROP, c, i % 2 == 0 ? RED : DEEP, 0.3F, 22,
                    Fx.randomDirection(level.getRandom()).scale(0.25D).add(0.0D, 0.12D, 0.0D), 0.0F);
            }
            fx.shockwave(c.subtract(0.0D, target.getBbHeight() * 0.45D, 0.0D), DEEP, 2.5F + stacks * 0.2F);
            if (stacks >= 6) {
                level.sendParticles(new BlastwaveParticleOptions(0.8F + stacks * 0.1F), c.x, target.getY() + 0.1D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            SpellKit.sound(level, c, SoundEvents.SCULK_CATALYST_BLOOM, 1.2F, 0.8F);
            SpellKit.sound(level, c, SoundEvents.SLIME_BLOCK_BREAK, 1.2F, 0.6F);
            SpellKit.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 0.4F, 1.6F);
        }
    }

    public static final class Retribution extends Spell {
        static final net.minecraft.resources.Identifier SOURCE = Folio.id("retribution");
        static final int WINDOW = 20 * 6;
        static final float SHARE = 0.5F;
        static final int CHARGE_LIFETIME = 20 * 30;
        private static final int OUTLINE_LEASE = 40;

        static final class Store { float damage; }
        record Charge(float amount, int level, long expires) {}
        private static final Map<UUID, Charge> CHARGED = new HashMap<>();
        private static boolean discharging;

        public Retribution() {
            super(Folio.id("retribution"), Component.translatable("spell.lamplight.retribution"),
                SpellSchool.BLOOD, 20, 0, 20 * 24, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.NOVA; }
        static float cap(final int level) { return (float) tierD(level, 8.0, 12.0, 16.0, 22.0, 30.0); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            CHARGED.remove(player.getUUID());
            Fx fx = Fx.on(level);
            fx.flash(center(player), Fx.Palette.BLOOD.highlight(), 3.0F, 6);
            fx.shockwave(player.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.BLOOD.primary(), 2.5F);
            SpellKit.sound(level, player, SoundEvents.WARDEN_HEARTBEAT, 1.2F, 0.8F);
            SpellKit.sound(level, player, SoundEvents.SOUL_ESCAPE.value(), 0.8F, 0.6F);

            TimedBuffs.Buff buff = TimedBuffs.start(player, this, spellLevel, WINDOW, true, new TimedBuffs.Listener() {
                @Override
                public void onTick(final ServerPlayer p, final TimedBuffs.Buff b) {
                    if (p.tickCount % 20 == 0) {
                        SpellOutline.apply(p, SOURCE, SpellOutline.RETRIBUTION_RED, OUTLINE_LEASE);
                        SpellKit.sound(level, p, SoundEvents.WARDEN_HEARTBEAT, 0.5F, 0.9F);
                    }
                    if (p.tickCount % 10 == 0 && b.state instanceof Store store) {
                        p.sendSystemMessage(Component.translatable("message.lamplight.retribution.stored",
                            String.format("%.1f", store.damage)), true);
                    }
                    if (p.tickCount % 5 == 0) {
                        fx.sprite(FxSprite.DROP, center(p).add((level.getRandom().nextDouble() - 0.5D) * 0.8D, 0.6D, (level.getRandom().nextDouble() - 0.5D) * 0.8D),
                            Fx.Palette.BLOOD.primary(), 0.22F, 12, new Vec3(0.0D, -0.05D, 0.0D), 0.0F);
                    }
                }

                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff b, final boolean expired) {
                    float stored = b.state instanceof Store store ? store.damage : 0.0F;
                    float amount = Math.min(cap(b.level), stored * SHARE);
                    if (!expired || amount < 0.5F) {
                        SpellOutline.remove(p, SOURCE);
                        if (expired) {
                            SpellKit.sound(level, p, SoundEvents.BEACON_DEACTIVATE, 0.5F, 0.6F);
                        }
                        return;
                    }
                    Charge charge = new Charge(amount, b.level, p.level().getGameTime() + CHARGE_LIFETIME);
                    CHARGED.put(p.getUUID(), charge);
                    fx.burst(center(p), Fx.Palette.BLOOD.primary(), 1.0F);
                    SpellKit.sound(level, p, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 0.8F, 0.7F);
                    p.sendSystemMessage(Component.translatable("message.lamplight.retribution.charged",
                        String.format("%.1f", amount)), true);
                    keepOutline(p, charge);
                }
            });
            buff.state = new Store();
            SpellOutline.apply(player, SOURCE, SpellOutline.RETRIBUTION_RED, OUTLINE_LEASE);
        }

        private static void keepOutline(final ServerPlayer player, final Charge charge) {
            SpellKit.every(0, () -> {
                if (CHARGED.get(player.getUUID()) != charge) {
                    return false;
                }
                if (player.isRemoved() || !player.isAlive() || player.level().getGameTime() >= charge.expires()) {
                    CHARGED.remove(player.getUUID(), charge);
                    SpellOutline.remove(player, SOURCE);
                    return false;
                }
                if (player.tickCount % 20 == 0) {
                    SpellOutline.apply(player, SOURCE, SpellOutline.RETRIBUTION_RED, OUTLINE_LEASE);
                }
                return true;
            });
        }

        static void onDamageTaken(final LivingEntity victim, final float taken) {
            if (taken > 0.0F && victim instanceof ServerPlayer player
                && TimedBuffs.get(player, RETRIBUTION) instanceof TimedBuffs.Buff buff && buff.state instanceof Store store) {
                store.damage += taken;
            }
        }

        static void onDamageDealt(final ServerLevel level, final LivingEntity victim, final DamageSource source) {
            if (CHARGED.isEmpty() || discharging || !(source.getEntity() instanceof ServerPlayer attacker)
                || attacker == victim || !SpellCombat.canHarm(attacker, victim)) {
                return;
            }
            Charge charge = CHARGED.remove(attacker.getUUID());
            if (charge == null) {
                return;
            }
            SpellOutline.remove(attacker, SOURCE);
            Fx fx = Fx.on(level);
            Vec3 from = center(attacker);
            Vec3 to = center(victim);
            fx.beam(FxSprite.BEAM_SOFT, from, to, Fx.Palette.BLOOD.primary(), 0.25F, 6);
            fx.flash(to, Fx.Palette.BLOOD.highlight(), 3.5F, 6);
            fx.shockwave(victim.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.BLOOD.primary(), 3.0F);
            fx.burst(to, Fx.Palette.BLOOD.primary(), 1.3F);
            SpellKit.sound(level, victim, SoundEvents.MACE_SMASH_GROUND, 1.0F, 0.8F);
            SpellKit.sound(level, victim, SoundEvents.WARDEN_HEARTBEAT, 1.0F, 1.2F);
            discharging = true;
            try {
                SpellCombat.damage(level, attacker, victim, SpellSchool.BLOOD, charge.amount(), 0);
            } finally {
                discharging = false;
            }
        }
    }
}
