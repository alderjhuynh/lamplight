package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class NatureSpells {
    private NatureSpells() {}

    public static final Spell BRIAR_FIELD = Spells.register(new BriarField());
    public static final Spell CONTAGION = Spells.register(new Contagion());

    public static void init() {
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final Map<UUID, Vec3> BRIARS = new HashMap<>();

    public static final class BriarField extends ChanneledSpell {
        public BriarField() {
            super(Folio.id("briar_field"), Component.translatable("spell.lamplight.briar_field"),
                SpellSchool.NATURE, 14, 0.5D, 20 * 16, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SPREAD; }
        @Override public int maxChannelTicks(final int level) { return tier(level, 100, 120, 140, 160, 200); }
        static double radius(final int level) { return tierD(level, 3.0, 3.5, 4.0, 4.5, 5.5); }
        static float tickDamage(final int level) { return (float) tierD(level, 1.0, 1.4, 1.9, 2.5, 3.2); }

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            Vec3 aim = SpellCombat.aimPoint(level, caster, 16.0D);
            BlockPos ground = BlockPos.containing(aim);
            for (int i = 0; i < 4 && !level.getBlockState(ground.below()).isSolid(); i++) {
                ground = ground.below();
            }
            Vec3 center = new Vec3(aim.x, ground.getY(), aim.z);
            BRIARS.put(caster.getUUID(), center);
            Fx fx = Fx.on(level);
            fx.glyph(FxSprite.GLYPH_NATURE, center.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.NATURE.primary(), (float) radius(spellLevel), 20 * 6);
            fx.shockwave(center.add(0.0D, 0.1D, 0.0D), Fx.Palette.NATURE.deep(), (float) radius(spellLevel) * 1.3F);
            SpellKit.sound(level, center, SoundEvents.SWEET_BERRY_BUSH_BREAK, 1.5F, 0.6F);
            SpellKit.sound(level, center, SoundEvents.ROOTED_DIRT_BREAK, 1.5F, 0.6F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            Vec3 center = BRIARS.get(caster.getUUID());
            if (center == null) {
                return false;
            }
            double radius = radius(spellLevel);
            Fx fx = Fx.on(level);
            for (int i = 0; i < 3; i++) {
                double a = level.getRandom().nextDouble() * Math.PI * 2.0D;
                double r = radius * Math.sqrt(level.getRandom().nextDouble());
                Vec3 at = center.add(Math.cos(a) * r, 0.1D, Math.sin(a) * r);
                fx.sprite(FxSprite.THORN, at, i == 0 ? 0x5C8F3A : Fx.Palette.NATURE.primary(), 0.8F + level.getRandom().nextFloat() * 0.8F, 26,
                    new Vec3(0.0D, 0.04D, 0.0D), 0.0F);
            }
            if (heldTicks % 3 == 0) {
                fx.tumble(FxSprite.LEAF, center.add((level.getRandom().nextDouble() - 0.5D) * radius * 2.0D, 0.4D, (level.getRandom().nextDouble() - 0.5D) * radius * 2.0D),
                    Fx.Palette.NATURE.primary(), 0.35F, 30, new Vec3(0.0D, 0.04D, 0.0D), 0.01F, false);
            }
            if (heldTicks % 20 == 0) {
                fx.ring(FxSprite.RING_THIN, center.add(0.0D, 0.08D, 0.0D), UP, Fx.Palette.NATURE.highlight(), (float) radius, 14);
            }
            if (heldTicks % 10 == 5) {
                for (LivingEntity target : SpellCombat.harmableNear(level, caster, center, radius)) {
                    if (target.getY() > center.y + 3.0D) {
                        continue;
                    }
                    SpellCombat.damage(level, caster, target, SpellSchool.NATURE, tickDamage(spellLevel), 1);
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, spellLevel >= 4 ? 1 : 0));
                    com.aura.lamplight.folio.warlock.Devotion.poisoned(target, caster, 60);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1 + spellLevel / 3));
                    fx.sparks(target.position().add(0.0D, 0.2D, 0.0D), 3, 0.1D, Fx.Palette.NATURE.primary(), 0.08F, 8);
                    fx.sprite(FxSprite.THORN, target.position().add(0.0D, 0.2D, 0.0D), 0x5C8F3A, 0.9F, 10, new Vec3(0.0D, 0.05D, 0.0D), 0.0F);
                }
                SpellKit.sound(level, center, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.8F, 0.6F);
            }
            return true;
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            Vec3 center = BRIARS.remove(caster.getUUID());
            if (center == null) {
                return;
            }
            Fx fx = Fx.on(level);
            fx.aura(center.add(0.0D, 0.2D, 0.0D), radius(spellLevel), 24, 0x5C8F3A, 0.5F, 0.03D);
            SpellKit.sound(level, center, SoundEvents.GRASS_BREAK, 1.2F, 0.5F);
        }
    }

    public static final class Contagion extends Spell {
        public Contagion() {
            super(Folio.id("contagion"), Component.translatable("spell.lamplight.contagion"),
                SpellSchool.NATURE, 20, 0, 20 * 12, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.CLENCH; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(28.0D); }
        static double radius(final int level) { return tierD(level, 5.0, 6.0, 7.0, 8.0, 10.0); }
        static int maxTargets(final int level) { return tier(level, 2, 3, 4, 5, 7); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity source = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            MobEffectInstance poison = source == null ? null : source.getEffect(MobEffects.POISON);
            if (source == null || poison == null) {
                SpellKit.fail(caster, "contagion.no_poison");
                return;
            }
            Fx fx = Fx.on(level);
            Vec3 from = source.getBoundingBox().getCenter();
            fx.burst(from, Fx.Palette.NATURE.primary(), 1.3F);
            fx.ring(FxSprite.RING_SOFT, source.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.NATURE.primary(), (float) radius(spellLevel), 12);
            fx.glyph(FxSprite.GLYPH_NATURE, source.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.NATURE.deep(), 1.8F, 18);
            List<LivingEntity> near = SpellCombat.harmableNear(level, caster, source.position(), radius(spellLevel));
            near.remove(source);
            int spread = 0;
            for (LivingEntity target : near) {
                if (spread >= maxTargets(spellLevel)) {
                    break;
                }
                Vec3 to = target.getBoundingBox().getCenter();
                int duration = Math.max(poison.getDuration(), 100);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, duration, poison.getAmplifier()));
                com.aura.lamplight.folio.warlock.Devotion.poisoned(target, caster, duration);
                SpellCombat.damage(level, caster, target, SpellSchool.NATURE, 1.5F + spellLevel * 0.5F, 1);
                Vec3 span = to.subtract(from);
                int steps = Math.max(4, (int) (span.length() * 2.5D));
                for (int i = 0; i < steps; i++) {
                    double t = i / (double) steps;
                    Vec3 p = from.add(span.scale(t)).add(0.0D, Math.sin(t * Math.PI) * 0.8D, 0.0D);
                    fx.glow(p, i % 2 == 0 ? Fx.Palette.NATURE.primary() : 0xB5E86A, 0.35F, 10 + i % 6, Vec3.ZERO);
                }
                fx.burst(to, Fx.Palette.NATURE.primary(), 0.8F);
                fx.tumble(FxSprite.LEAF, to, Fx.Palette.NATURE.primary(), 0.3F, 20, new Vec3(0.0D, 0.1D, 0.0D), 0.03F, false);
                spread++;
            }
            if (spread == 0) {
                SpellKit.sound(level, source, SoundEvents.SLIME_SQUISH, 0.8F, 0.6F);
            }
            SpellKit.sound(level, source, SoundEvents.SLIME_BLOCK_BREAK, 1.2F, 0.5F);
            SpellKit.sound(level, source, SoundEvents.SPIDER_AMBIENT, 0.6F, 0.5F);
            SpellKit.sound(level, source, SoundEvents.BREWING_STAND_BREW, 1.0F, 0.6F);
        }
    }
}
