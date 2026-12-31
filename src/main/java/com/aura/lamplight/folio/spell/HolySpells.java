package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.effect.RetributionHooks;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.SpellOutline;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.fx.HullFx;
import com.aura.lamplight.folio.holy.HolyHealing;
import com.aura.lamplight.folio.holy.ReprieveWards;
import com.aura.lamplight.folio.particle.BlastwaveParticleOptions;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class HolySpells {
    private HolySpells() {}

    public static final Spell SANCTUARY = Spells.register(new Sanctuary());
    public static final Spell ABSOLUTION = Spells.register(new Absolution());
    public static final Spell REPRIEVE = Spells.register(new Reprieve());
    public static final Spell BENEDICTION = Spells.register(new Benediction());
    public static final Spell CENSURE = Spells.register(new Censure());
    public static final Spell PENANCE = Spells.register(new Penance());
    public static final Spell BINDING = Spells.register(new Binding());

    public static void init() {
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final int GOLD = 0xFFD23F;
    private static final int PALE = 0xFFF2B0;
    private static final net.minecraft.resources.Identifier BENEDICTION_OUTLINE = Folio.id("benediction");
    private static final net.minecraft.resources.Identifier SANCTUARY_OUTLINE = Folio.id("sanctuary");

    public static void registerHooks() {
        ReprieveWards.registerHooks();
        ServerLivingEntityEvents.AFTER_DAMAGE.register(HolySpells::afterDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(Binding::afterDamage);
        RetributionHooks.register(Censure::onRetribution);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            Binding.BOUND.remove(id);
            HolyHealing.forget(id);
            SANCTUARIES.remove(id);
        });
    }

    private static final TargetProfile ALLY_AIM = TargetProfile.help(24.0D);

    private static LivingEntity aimedAlly(final ServerLevel level, final Player caster) {
        LivingEntity aimed = SpellTargeting.resolve(level, caster, ALLY_AIM);
        return aimed != null ? aimed : caster;
    }

    private static Vec3 center(final LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    private static final class Still {
        Vec3 last;
        int ticks;
    }

    private static final Map<UUID, Map<UUID, Still>> SANCTUARIES = new HashMap<>();

    public static final class Sanctuary extends ChanneledSpell {
        private static final Map<UUID, Vec3> CENTERS = new HashMap<>();

        public Sanctuary() {
            super(Folio.id("sanctuary"), Component.translatable("spell.lamplight.sanctuary"),
                SpellSchool.HOLY, 20, 0.6D, 20 * 20, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.BLESS; }
        @Override public int maxChannelTicks(final int level) { return tier(level, 120, 160, 200, 240, 300); }
        static double radius(final int level) { return tierD(level, 4.0, 4.5, 5.0, 6.0, 7.0); }
        static int ramp(final int level) { return tier(level, 90, 75, 60, 50, 40); }
        static float base(final int level) { return (float) tierD(level, 0.5, 0.7, 0.9, 1.2, 1.6); }

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            CENTERS.put(caster.getUUID(), caster.position());
            SANCTUARIES.put(caster.getUUID(), new HashMap<>());
            Fx fx = Fx.on(level);
            Vec3 c = caster.position();
            fx.flash(c.add(0.0D, 0.6D, 0.0D), PALE, (float) radius(spellLevel), 8);
            fx.shockwave(c.add(0.0D, 0.1D, 0.0D), GOLD, (float) radius(spellLevel) * 1.4F);
            level.sendParticles(new BlastwaveParticleOptions((float) radius(spellLevel) * 0.8F), c.x, c.y + 0.1D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            SpellKit.sound(level, c, SoundEvents.BEACON_ACTIVATE, 1.2F, 1.4F);
            SpellKit.sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.8F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            Vec3 c = CENTERS.get(caster.getUUID());
            Map<UUID, Still> stills = SANCTUARIES.get(caster.getUUID());
            if (c == null || stills == null) {
                return false;
            }
            double radius = radius(spellLevel);
            Fx fx = Fx.on(level);
            List<LivingEntity> inside = SpellCombat.friendliesNear(level, caster, c, radius);
            for (LivingEntity e : inside) {
                Still s = stills.computeIfAbsent(e.getUUID(), id -> new Still());
                Vec3 p = e.position();
                if (s.last != null && p.subtract(s.last).horizontalDistanceSqr() > 0.0016D) {
                    s.ticks = 0;
                } else {
                    s.ticks++;
                }
                s.last = p;
            }
            stills.keySet().removeIf(id -> inside.stream().noneMatch(e -> e.getUUID().equals(id)));

            if (heldTicks % 20 == 0) {
                fx.glyph(FxSprite.GLYPH_HOLY, c.add(0.0D, 0.06D, 0.0D), UP, GOLD, (float) radius, 26);
                fx.ring(FxSprite.RING_THIN, c.add(0.0D, 0.08D, 0.0D), UP, PALE, (float) radius, 12);
            }
            if (heldTicks % 10 == 0) {
                fx.ring(FxSprite.RING_SOFT, c.add(0.0D, 0.12D, 0.0D), UP, GOLD, (float) radius, 14);
            }
            if (heldTicks % 2 == 0) {
                double ea = level.getRandom().nextDouble() * Math.PI * 2.0D;
                Vec3 edge = c.add(Math.cos(ea) * radius, 0.1D, Math.sin(ea) * radius);
                fx.sprite(FxSprite.SPARKLE, edge, GOLD, 0.3F, 24, new Vec3(0.0D, 0.09D, 0.0D), 0.0F);
            }
            if (heldTicks % 30 == 0) {
                fx.column(c, 3.0D, radius * 0.35D, PALE, 10);
            }
            if (heldTicks % 4 == 0) {
                double a = level.getRandom().nextDouble() * Math.PI * 2.0D;
                double r = radius * Math.sqrt(level.getRandom().nextDouble());
                fx.sprite(FxSprite.SPARKLE, c.add(Math.cos(a) * r, 0.1D, Math.sin(a) * r), PALE, 0.25F, 20, new Vec3(0.0D, 0.06D, 0.0D), 0.0F);
                fx.column(c, 4.0D, 0.4D, GOLD, 3);
            }
            for (LivingEntity e : inside) {
                Still s = stills.get(e.getUUID());
                float ramp = Mth.clamp(s.ticks / (float) ramp(spellLevel), 0.0F, 1.0F);
                // Everyone covered is outlined; the outline whitens as the stand-still bonus ramps to full.
                if (heldTicks % 5 == 0) {
                    int outline = ramp >= 1.0F ? 0xFFFFFF : ramp > 0.1F ? PALE : GOLD;
                    SpellOutline.apply(e, SANCTUARY_OUTLINE, outline, 12);
                }
                if (heldTicks % 20 == 0) {
                    fx.ring(FxSprite.RING_THIN, e.position().add(0.0D, 0.08D, 0.0D), UP, ramp >= 1.0F ? 0xFFFFFFFF : GOLD, 0.9F + ramp * 0.6F, 10);
                }
                if (heldTicks % 5 == 0 && ramp > 0.1F) {
                    int motes = 1 + (int) (ramp * 3.0F);
                    for (int i = 0; i < motes; i++) {
                        double a = heldTicks * 0.3D + i * 2.1D;
                        fx.sprite(FxSprite.SPARKLE, e.position().add(Math.cos(a) * 0.6D, 0.2D, Math.sin(a) * 0.6D),
                            ramp > 0.8F ? 0xFFFFFF : PALE, 0.2F + ramp * 0.15F, 14, new Vec3(0.0D, 0.07D, 0.0D), 0.0F);
                    }
                }
                if (heldTicks % 10 == 5) {
                    float healed = HolyHealing.heal(caster, e, base(spellLevel) * (0.25F + 1.75F * ramp)
                        * com.aura.lamplight.folio.server.SpellbookBonuses.schoolPower(caster, SpellSchool.HOLY));
                    if (healed > 0.0F) {
                        fx.burst(center(e), ramp >= 1.0F ? 0xFFFFFFFF : GOLD, 0.5F + ramp * 0.4F);
                        fx.sprite(FxSprite.CROSS_HOLY, center(e).add(0.0D, 0.5D, 0.0D), PALE, 0.35F, 14, new Vec3(0.0D, 0.07D, 0.0D), 0.0F);
                        fx.beam(FxSprite.BEAM_SOFT, c.add(0.0D, 0.3D, 0.0D), center(e), GOLD, 0.12F, 5);
                        if (e instanceof ServerPlayer) {
                            SpellKit.sound(level, center(e), SoundEvents.AMETHYST_BLOCK_CHIME, 0.4F, 1.8F);
                        }
                    }
                    if (ramp >= 1.0F && heldTicks % 20 == 5) {
                        fx.ring(FxSprite.RING_SOFT, e.position().add(0.0D, 0.1D, 0.0D), UP, 0xFFFFFFFF, 1.6F, 8);
                    }
                }
            }
            if (heldTicks % 40 == 0) {
                SpellKit.sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.0F + level.getRandom().nextFloat() * 0.6F);
            }
            return true;
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            Vec3 c = CENTERS.remove(caster.getUUID());
            Map<UUID, Still> covered = SANCTUARIES.remove(caster.getUUID());
            if (covered != null) {
                for (UUID id : covered.keySet()) {
                    if (level.getEntity(id) instanceof LivingEntity covered1) {
                        SpellOutline.remove(covered1, SANCTUARY_OUTLINE);
                    }
                }
            }
            if (c != null) {
                Fx.on(level).ring(FxSprite.RING_SOFT, c.add(0.0D, 0.1D, 0.0D), UP, GOLD, (float) radius(spellLevel), 12);
                SpellKit.sound(level, c, SoundEvents.BEACON_DEACTIVATE, 1.0F, 1.5F);
            }
        }
    }


    public static final class Absolution extends Spell {
        private static final net.minecraft.resources.Identifier MODIFIER = Folio.id("absolution_absorption");

        public Absolution() {
            super(Folio.id("absolution"), Component.translatable("spell.lamplight.absolution"),
                SpellSchool.HOLY, 22, 0, 20 * 14, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.BLESS; }
        @Override public TargetProfile targeting(final int level) { return ALLY_AIM; }
        static float perStack(final int level) { return (float) tierD(level, 1.0, 1.5, 2.0, 2.5, 3.5); }
        static float cap(final int level) { return (float) tierD(level, 8.0, 12.0, 16.0, 20.0, 28.0); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = aimedAlly(level, caster);
            int removed = 0;
            for (SchoolStatus status : SchoolStatus.values()) {
                if (status.recipient() == SchoolStatus.Recipient.TARGET) {
                    removed += SpellKit.consume(target, status);
                }
            }
            for (MobEffectInstance effect : new ArrayList<>(target.getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    target.removeEffect(effect.getEffect());
                    removed++;
                }
            }
            Fx fx = Fx.on(level);
            Vec3 c = center(target);
            if (removed == 0) {
                SpellKit.fail(caster, "absolution.nothing");
                fx.ring(FxSprite.RING_SOFT, target.position().add(0.0D, 0.1D, 0.0D), UP, PALE, 1.8F, 8);
                return;
            }
            float hearts = Math.min(cap(spellLevel), removed * perStack(spellLevel));
            AttributeInstance max = target.getAttribute(Attributes.MAX_ABSORPTION);
            float want = Math.max(target.getAbsorptionAmount(), hearts);
            if (max != null) {
                max.removeModifier(MODIFIER);
                double extra = Math.max(0.0D, want - max.getValue());
                if (extra > 0.0D) {
                    max.addTransientModifier(new AttributeModifier(MODIFIER, extra, AttributeModifier.Operation.ADD_VALUE));
                }
            }
            target.setAbsorptionAmount(want);
            SpellKit.later(20 * 30, () -> {
                AttributeInstance a = target.getAttribute(Attributes.MAX_ABSORPTION);
                if (a != null) {
                    a.removeModifier(MODIFIER);
                    if (target.getAbsorptionAmount() > a.getValue()) {
                        target.setAbsorptionAmount((float) a.getValue());
                    }
                }
            });
            ReprieveWards.erase(target);

            fx.flash(c, 0xFFFFFFFF, 4.5F, 7);
            fx.shockwave(target.position().add(0.0D, 0.1D, 0.0D), GOLD, 4.0F);
            fx.glyph(FxSprite.GLYPH_HOLY, target.position().add(0.0D, 0.06D, 0.0D), UP, GOLD, 2.4F, 26);
            fx.column(target.position(), 3.0D, 0.5D, PALE, 12);
            for (int i = 0; i < Math.min(10, removed + 4); i++) {
                fx.sprite(FxSprite.CROSS_HOLY, c.add(Fx.randomDirection(level.getRandom()).scale(0.7D)), PALE, 0.5F, 20, new Vec3(0.0D, 0.07D, 0.0D), 0.0F);
            }
            HullFx.pillar(level, target.position(), 3.5F, 0.35F, 0xFFFFFF, GOLD, 12, 24.0F);
            SpellKit.sound(level, c, SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.6F);
            SpellKit.sound(level, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.8F);
            SpellKit.sound(level, c, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.4F);
        }
    }

    public static final class Reprieve extends Spell {
        public Reprieve() {
            super(Folio.id("reprieve"), Component.translatable("spell.lamplight.reprieve"),
                SpellSchool.HOLY, 26, 0, 20 * 28, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.BLESS; }
        @Override public TargetProfile targeting(final int level) { return ALLY_AIM; }
        static int ward(final int level) { return tier(level, 20 * 10, 20 * 14, 20 * 18, 20 * 22, 20 * 30); }
        static int trickle(final int level) { return tier(level, 20 * 6, 20 * 8, 20 * 8, 20 * 10, 20 * 12); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = aimedAlly(level, caster);
            ReprieveWards.start(level, target, ward(spellLevel), trickle(spellLevel));
            Fx fx = Fx.on(level);
            Vec3 c = center(target);
            fx.flash(c, PALE, 3.5F, 6);
            fx.glyph(FxSprite.GLYPH_HOLY, target.position().add(0.0D, 0.06D, 0.0D), UP, GOLD, 2.0F, 24);
            fx.ring(FxSprite.RING_THIN, c, caster.getViewVector(1.0F), GOLD, 2.2F, 10);
            fx.aura(c, 1.0D, 14, GOLD, 0.3F, 0.03D);
            SpellKit.sound(level, c, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.2F);
            SpellKit.sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.6F);
        }
    }

    private record Blessing(UUID caster, long end, int level) {}

    private static final Map<UUID, Blessing> BLESSED = new HashMap<>();

    private static void afterDamage(final LivingEntity entity, final DamageSource source, final float base, final float taken, final boolean blocked) {
        if (taken <= 0.0F || BLESSED.isEmpty() || !(source.getEntity() instanceof LivingEntity attacker)
            || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        Blessing blessing = BLESSED.get(attacker.getUUID());
        if (blessing == null || level.getGameTime() > blessing.end()
            || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (!(level.getEntity(blessing.caster()) instanceof LivingEntity healer)) {
            return;
        }
        float share = Benediction.share(blessing.level());
        Fx fx = Fx.on(level);
        fx.flash(center(attacker), PALE, 2.0F, 4);
        fx.ring(FxSprite.RING_THIN, attacker.position().add(0.0D, 0.1D, 0.0D), UP, GOLD, 1.8F, 8);
        SpellKit.sound(level, center(attacker), SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.5F);
        for (LivingEntity ally : SpellCombat.friendliesNear(level, attacker, attacker.position(), 8.0D)) {
            float amount = taken * share * (ally == attacker ? 1.0F : 0.6F);
            float healed = HolyHealing.heal(healer, ally, amount
                * com.aura.lamplight.folio.server.SpellbookBonuses.schoolPower(healer, SpellSchool.HOLY));
            if (healed > 0.0F && ally != attacker) {
                Vec3 from = center(attacker);
                Vec3 to = center(ally);
                fx.beam(FxSprite.BEAM_SOFT, from, to, GOLD, 0.2F, 6);
                for (int i = 0; i < 6; i++) {
                    fx.glow(from.lerp(to, i / 6.0D).add(0.0D, Math.sin(i / 6.0D * Math.PI) * 0.4D, 0.0D), GOLD, 0.3F, 8, Vec3.ZERO);
                }
            }
            if (healed > 0.0F) {
                fx.burst(center(ally), GOLD, 0.7F);
                fx.ring(FxSprite.RING_SOFT, ally.position().add(0.0D, 0.1D, 0.0D), UP, PALE, 1.5F, 8);
            }
            fx.sprite(FxSprite.CROSS_HOLY, center(ally).add(0.0D, 0.3D, 0.0D), PALE, 0.4F, 12, new Vec3(0.0D, 0.06D, 0.0D), 0.0F);
        }
    }

    public static final class Benediction extends Spell {
        public Benediction() {
            super(Folio.id("benediction"), Component.translatable("spell.lamplight.benediction"),
                SpellSchool.HOLY, 24, 0, 20 * 24, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.BLESS; }
        @Override public TargetProfile targeting(final int level) { return ALLY_AIM; }
        static int duration(final int level) { return tier(level, 20 * 10, 20 * 14, 20 * 18, 20 * 22, 20 * 30); }
        static float share(final int level) { return (float) tierD(level, 0.15, 0.20, 0.25, 0.30, 0.40); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = aimedAlly(level, caster);
            long end = level.getGameTime() + duration(spellLevel);
            Blessing blessing = new Blessing(caster.getUUID(), end, spellLevel);
            BLESSED.put(target.getUUID(), blessing);
            Fx fx = Fx.on(level);
            Vec3 c = center(target);
            fx.flash(c, PALE, 3.5F, 6);
            fx.shockwave(target.position().add(0.0D, 0.1D, 0.0D), GOLD, 3.5F);
            fx.glyph(FxSprite.GLYPH_HOLY, target.position().add(0.0D, 0.06D, 0.0D), UP, GOLD, 2.2F, 24);
            HullFx.pillar(level, target.position(), 3.0F, 0.3F, 0xFFFFFF, GOLD, 14, 24.0F);
            SpellKit.sound(level, c, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.2F);
            SpellKit.sound(level, c, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.8F);
            int[] age = {0};
            SpellKit.every(0, () -> {
                if (BLESSED.get(target.getUUID()) != blessing || !target.isAlive() || level.getGameTime() > end) {
                    BLESSED.remove(target.getUUID(), blessing);
                    SpellOutline.remove(target, BENEDICTION_OUTLINE);
                    fx.ring(FxSprite.RING_SOFT, target.position().add(0.0D, 0.1D, 0.0D), UP, GOLD, 1.6F, 8);
                    SpellKit.sound(level, center(target), SoundEvents.BEACON_DEACTIVATE, 0.6F, 1.6F);
                    return false;
                }
                age[0]++;
                SpellOutline.apply(target, BENEDICTION_OUTLINE, GOLD, 10);
                if (age[0] % 4 == 0) {
                    double a = age[0] * 0.3D;
                    fx.sprite(FxSprite.SPARKLE, target.position().add(Math.cos(a) * 0.55D, 0.1D + (age[0] % 40) / 40.0D * target.getBbHeight(), Math.sin(a) * 0.55D),
                        GOLD, 0.2F, 12, new Vec3(0.0D, 0.03D, 0.0D), 0.0F);
                }
                if (age[0] % 10 == 0) {
                    fx.ring(FxSprite.RING_THIN, target.position().add(0.0D, target.getBbHeight() + 0.35D, 0.0D), UP, GOLD, 0.7F, 12);
                    fx.ring(FxSprite.RING_SOFT, target.position().add(0.0D, 0.08D, 0.0D), UP, PALE, 1.3F, 10);
                }
                return true;
            });
        }
    }

    private record Censured(UUID caster, long end, int level) {}

    private static final Map<UUID, Censured> CENSURED = new HashMap<>();

    public static final class Censure extends Spell {
        public Censure() {
            super(Folio.id("censure"), Component.translatable("spell.lamplight.censure"),
                SpellSchool.HOLY, 18, 0, 20 * 10, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SIGIL; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(30.0D); }
        static int stacks(final int level) { return tier(level, 3, 4, 5, 6, 8); }
        static float healPerStack(final int level) { return (float) tierD(level, 0.3, 0.4, 0.5, 0.7, 1.0); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            if (target == null) {
                SpellKit.fail(caster, "censure.no_target");
                return;
            }
            SchoolEffects.grant(SchoolStatus.JUDGEMENT, target, caster, stacks(spellLevel));
            CENSURED.put(target.getUUID(), new Censured(caster.getUUID(), level.getGameTime() + 20 * 25, spellLevel));
            Fx fx = Fx.on(level);
            Vec3 from = caster.getEyePosition().add(SpellAim.direction(caster, 1.0F).scale(0.8D)).add(0.0D, -0.3D, 0.0D);
            Vec3 to = center(target);
            fx.beam(FxSprite.BEAM_SOFT, from, to, GOLD, 0.25F, 6);
            fx.line(from, to, 0.4D, PALE, 0.3F, 8);
            fx.flash(to, PALE, 2.0F, 5);
            fx.glyph(FxSprite.GLYPH_HOLY, target.position().add(0.0D, 0.06D, 0.0D), UP, GOLD, 1.8F, 22);
            fx.sprite(FxSprite.CROSS_HOLY, target.position().add(0.0D, target.getBbHeight() + 0.7D, 0.0D), GOLD, 0.8F, 24, Vec3.ZERO, 0.0F);
            fx.shockwave(target.position().add(0.0D, 0.1D, 0.0D), GOLD, 2.5F);
            SpellKit.sound(level, to, SoundEvents.BELL_BLOCK, 1.2F, 1.4F);
            SpellKit.sound(level, to, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.8F);
        }

        static void onRetribution(final ServerLevel level, final LivingEntity target, final LivingEntity source) {
            Censured mark = CENSURED.remove(target.getUUID());
            if (mark == null || level.getGameTime() > mark.end()
                || !(level.getEntity(mark.caster()) instanceof LivingEntity caster)) {
                return;
            }
            float amount = healPerStack(mark.level()) * 10.0F;
            Fx fx = Fx.on(level);
            Vec3 from = target.position().add(0.0D, 1.0D, 0.0D);
            for (LivingEntity ally : SpellCombat.friendliesNear(level, caster, target.position(), 12.0D)) {
                if (HolyHealing.heal(caster, ally, amount
                    * com.aura.lamplight.folio.server.SpellbookBonuses.schoolPower(caster, SpellSchool.HOLY)) > 0.0F) {
                    Vec3 to = center(ally);
                    for (int i = 0; i < 8; i++) {
                        fx.glow(from.lerp(to, i / 8.0D).add(0.0D, Math.sin(i / 8.0D * Math.PI) * 0.8D, 0.0D), GOLD, 0.35F, 10, Vec3.ZERO);
                    }
                    fx.burst(to, PALE, 0.8F);
                    fx.sprite(FxSprite.CROSS_HOLY, to.add(0.0D, 0.5D, 0.0D), PALE, 0.5F, 16, new Vec3(0.0D, 0.06D, 0.0D), 0.0F);
                }
            }
            SpellKit.sound(level, from, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.6F);
        }
    }

    public static final class Penance extends ChargeSpell {
        private static final int CHARGE = 40;

        public Penance() {
            super(Folio.id("penance"), Component.translatable("spell.lamplight.penance"),
                SpellSchool.HOLY, 24, 20 * 16, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public int maxChargeTicks() { return CHARGE; }
        @Override public int maxHoldTicks() { return CHARGE + 20; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(36.0D); }
        static int window(final int level) { return tier(level, 20 * 10, 20 * 11, 20 * 12, 20 * 13, 20 * 15); }
        static float multiplier(final int level) { return (float) tierD(level, 0.6, 0.8, 1.0, 1.25, 1.6); }
        static float cap(final int level) { return (float) tierD(level, 30.0, 40.0, 55.0, 70.0, 100.0); }

        private float stored(final Player caster, final int spellLevel) {
            return Math.min(cap(spellLevel), HolyHealing.recent(caster, window(spellLevel)) * multiplier(spellLevel));
        }

        @Override
        public void chargeStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin) {
            if (stored(caster, levelOf(source)) < 1.0F) {
                SpellKit.fail(caster, "penance.no_healing");
            }
            SpellKit.sound(level, caster, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
        }

        @Override
        public boolean chargeTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int held) {
            int spellLevel = levelOf(source);
            float p = Mth.clamp(held / (float) CHARGE, 0.0F, 1.0F);
            float power = stored(caster, spellLevel);
            Fx fx = Fx.on(level);
            Vec3 hand = caster.getEyePosition().add(SpellAim.direction(caster, 1.0F).scale(0.8D)).add(0.0D, -0.3D, 0.0D);
            float glow = 0.3F + Math.min(1.2F, power / 30.0F) * p;
            fx.glow(hand, GOLD, glow, 3, Vec3.ZERO);
            fx.glow(hand, 0xFFFFFFFF, glow * 0.5F, 3, Vec3.ZERO);
            if (held % 2 == 0) {
                double a = held * 0.5D;
                fx.sprite(FxSprite.CROSS_HOLY, hand.add(Math.cos(a) * 0.3D, Math.sin(a * 1.2D) * 0.2D, Math.sin(a) * 0.3D), PALE, 0.22F, 6, Vec3.ZERO, 0.0F);
            }
            if (held % 5 == 0 && caster instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("message.lamplight.penance.stored", String.format("%.0f", power * (0.4F + 0.6F * p)))
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            }
            if (held == CHARGE) {
                fx.ring(FxSprite.RING_SOFT, caster.position().add(0.0D, 0.1D, 0.0D), UP, GOLD, 2.5F, 8);
                SpellKit.sound(level, caster, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.8F);
            }
            return true;
        }

        @Override
        public void chargeRelease(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int held) {
            int spellLevel = levelOf(source);
            float p = Mth.clamp(held / (float) CHARGE, 0.0F, 1.0F);
            float damage = stored(caster, spellLevel) * (0.4F + 0.6F * p);
            if (damage < 1.0F) {
                SpellKit.fail(caster, "penance.no_healing");
                return;
            }
            HolyHealing.clearRecent(caster);
            LivingEntity aimed = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            Vec3 impact = aimed != null ? aimed.position() : SpellCombat.aimPoint(level, caster, 36.0D);
            float width = 0.3F + Math.min(0.9F, damage / 50.0F);
            Fx fx = Fx.on(level);
            HullFx.pillar(level, impact, 50.0F, width, 0xFFFFFF, GOLD, 22, 28.0F);
            fx.flash(impact.add(0.0D, 0.5D, 0.0D), 0xFFFFFFFF, 3.0F + width * 4.0F, 8);
            fx.shockwave(impact.add(0.0D, 0.1D, 0.0D), GOLD, 5.0F);
            fx.glyph(FxSprite.GLYPH_HOLY, impact.add(0.0D, 0.06D, 0.0D), UP, GOLD, 3.0F, 30);
            level.sendParticles(new BlastwaveParticleOptions(4.0F), impact.x, impact.y + 0.1D, impact.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            fx.sparkCone(impact.add(0.0D, 0.2D, 0.0D), UP, 0.6D, 24, 0.5D, GOLD, 0.12F, 16);
            for (LivingEntity target : SpellCombat.harmableNear(level, caster, impact, 3.0D)) {
                double d = Math.sqrt(target.distanceToSqr(impact));
                float falloff = (float) (1.0D - 0.4D * Math.min(1.0D, d / 3.0D));
                SpellCombat.damageAs(level, caster, target, FolioDamageTypes.HOLY, damage * falloff);
                SpellCombat.shove(target, impact, 0.4D, 0.3D);
            }
            SpellKit.sound(level, impact, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5F, 1.6F);
            SpellKit.sound(level, impact, SoundEvents.BELL_RESONATE, 1.5F, 1.0F);
            SpellKit.sound(level, impact, SoundEvents.BEACON_DEACTIVATE, 1.2F, 1.8F);
        }

        @Override
        public void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
        }
    }

    public static final class Binding extends ChanneledSpell {
        static final net.minecraft.resources.Identifier SOURCE = Folio.id("binding");
        private static final int LEASE = 10;
        private static final int REFRESH_EVERY = 4;
        private static final int MIN_COOLDOWN_TICKS = 20 * 3;
        private static final Map<UUID, UUID> BOUND = new HashMap<>();

        public Binding() {
            super(Folio.id("binding"), Component.translatable("spell.lamplight.binding"),
                SpellSchool.HOLY, 16, 0.9D, 20 * 20, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SIGIL; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(range(level)); }
        @Override public int maxChannelTicks(final int level) { return tier(level, 60, 80, 100, 120, 160); }
        static double range(final int level) { return tierD(level, 16.0, 18.0, 20.0, 24.0, 28.0); }

        @Override
        public int cooldownTicks(final int level, final int activeTicks) {
            int maxActive = Math.max(1, maxChannelTicks(clampLevel(level)));
            float fraction = Mth.clamp(activeTicks / (float) maxActive, 0.0F, 1.0F);
            return Math.round(Mth.lerp(fraction, MIN_COOLDOWN_TICKS, cooldownTicks(level)));
        }

        private static void afterDamage(final LivingEntity entity, final DamageSource source, final float base,
                                        final float taken, final boolean blocked) {
            if (taken <= 0.0F || !(source.getEntity() instanceof ServerPlayer caster)) {
                return;
            }
            UUID bound = BOUND.get(caster.getUUID());
            if (bound != null && bound.equals(entity.getUUID())) {
                FolioCastHandler.cancelHold(caster, false);
            }
        }

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            if (target == null) {
                SpellKit.fail(caster, "binding.no_target");
                return;
            }
            if (!com.aura.lamplight.arcanum.server.StunHandler.stun(target, LEASE, SOURCE, true)) {
                SpellKit.fail(caster, "binding.immune");
                return;
            }
            BOUND.put(caster.getUUID(), target.getUUID());
            refreshChains(target);
            Fx fx = Fx.on(level);
            Vec3 c = center(target);
            fx.flash(c, Fx.Palette.HOLY.highlight(), 3.0F, 6);
            fx.glyph(FxSprite.GLYPH_HOLY, target.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.HOLY.primary(), 1.8F, 30);
            fx.burst(c, Fx.Palette.HOLY.primary(), 0.8F);
            SpellKit.sound(level, target, SoundEvents.CHAIN_PLACE, 1.2F, 0.8F);
            SpellKit.sound(level, target, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.6F);
            SpellKit.sound(level, caster, SoundEvents.ANVIL_LAND, 0.3F, 1.8F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            UUID id = BOUND.get(caster.getUUID());
            if (id == null || !(level.getEntity(id) instanceof LivingEntity target) || !target.isAlive()
                || target.distanceTo(caster) > range(spellLevel) + 6.0D) {
                return false;
            }
            if (heldTicks % REFRESH_EVERY == 0) {
                if (!com.aura.lamplight.arcanum.server.StunHandler.stun(target, LEASE, SOURCE, true)) {
                    return false;
                }
                refreshChains(target);
            }
            Fx fx = Fx.on(level);
            if (heldTicks % 3 == 0) {
                Vec3 from = caster.getEyePosition().add(SpellAim.direction(caster, 1.0F).scale(0.6D)).add(0.0D, -0.3D, 0.0D);
                fx.beam(FxSprite.BEAM_SOFT, from, center(target), Fx.Palette.HOLY.primary(), 0.12F, 4);
                double a = heldTicks * 0.35D;
                fx.sprite(FxSprite.SPARKLE, center(target).add(Math.cos(a) * 0.9D, (level.getRandom().nextDouble() - 0.5D) * 1.2D, Math.sin(a) * 0.9D),
                    Fx.Palette.HOLY.highlight(), 0.25F, 10, Vec3.ZERO, 0.0F);
            }
            if (heldTicks % 20 == 10) {
                SpellKit.sound(level, target, SoundEvents.CHAIN_HIT, 0.8F, 0.7F);
            }
            return true;
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            UUID id = BOUND.remove(caster.getUUID());
            if (id == null || !(level.getEntity(id) instanceof LivingEntity target)) {
                return;
            }
            com.aura.lamplight.arcanum.server.StunHandler.release(target, SOURCE);
            com.aura.lamplight.folio.fx.EntityFx.clear(target, com.aura.lamplight.folio.fx.EntityFx.Kind.CHAINS, SOURCE);
            Fx fx = Fx.on(level);
            fx.burst(center(target), Fx.Palette.HOLY.primary(), 0.9F);
            fx.shockwave(target.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.HOLY.highlight(), 2.2F);
            SpellKit.sound(level, target, SoundEvents.CHAIN_BREAK, 1.2F, 0.9F);
            SpellKit.sound(level, target, SoundEvents.BEACON_DEACTIVATE, 0.6F, 1.8F);
        }

        private static void refreshChains(final LivingEntity target) {
            com.aura.lamplight.folio.fx.EntityFx.set(target, com.aura.lamplight.folio.fx.EntityFx.Kind.CHAINS, SOURCE, 0xFFFFFFFF, LEASE + 4);
        }
    }
}
