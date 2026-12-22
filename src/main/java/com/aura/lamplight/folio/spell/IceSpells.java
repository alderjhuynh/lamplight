package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.effect.FolioEffects;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.util.Random;

public final class IceSpells {
    private IceSpells() {}

    public static final Spell HOARFROST = Spells.register(new Hoarfrost());
    public static final Spell SHATTER = Spells.register(new Shatter());
    public static final Spell COLD_SNAP = Spells.register(new ColdSnap());

    public static void init() {
    }

    private static Vec3 handPoint(final Player caster, final double forward) {
        return caster.getEyePosition().add(SpellAim.direction(caster, 1.0F).scale(forward)).add(0.0D, -0.28D, 0.0D);
    }

    public static final class Hoarfrost extends ChanneledSpell {
        public Hoarfrost() {
            super(Folio.id("hoarfrost"), Component.translatable("spell.lamplight.hoarfrost"),
                SpellSchool.ICE, 12, 0.6D, 20 * 14, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SPREAD; }

        private static final double HALF_ANGLE_DEG = 24.0D;

        @Override public int maxChannelTicks(final int level) { return tier(level, 80, 100, 120, 140, 180); }
        static double length(final int level) { return tierD(level, 5.0, 6.0, 7.0, 8.0, 9.5); }
        static int pulseEvery(final int level) { return tier(level, 10, 8, 7, 6, 5); }
        static float pulseDamage(final int level) { return (float) tierD(level, 0.5, 0.8, 1.1, 1.5, 2.0); }

        @Override
        protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
            SpellKit.sound(level, caster, SoundEvents.POWDER_SNOW_PLACE, 1.2F, 0.6F);
            SpellKit.sound(level, caster, SoundEvents.GLASS_PLACE, 0.8F, 1.6F);
        }

        @Override
        protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                      final int spellLevel, final int heldTicks, final int remaining) {
            Fx fx = Fx.on(level);
            Vec3 view = SpellAim.direction(caster, 1.0F).normalize();
            Vec3 hand = handPoint(caster, 0.9D);
            double len = length(spellLevel);
            double spread = Math.tan(Math.toRadians(HALF_ANGLE_DEG));
            Random random = new Random(level.getRandom().nextLong());

            for (int i = 0; i < 4; i++) {
                double speed = 0.30D + random.nextDouble() * 0.30D;
                int life = Math.max(4, (int) Math.ceil(len / speed));
                float turn = (random.nextBoolean() ? 1.0F : -1.0F) * (0.22F + random.nextFloat() * 0.18F);
                fx.spiral(FxSprite.SNOWFLAKE, hand, view.scale(speed), turn,
                    random.nextInt(3) == 0 ? Fx.Palette.ICE.primary() : Fx.Palette.ICE.highlight(),
                    0.26F + random.nextFloat() * 0.16F, life);
            }
            if (heldTicks % 3 == 0) {
                Vec3 side = view.cross(Math.abs(view.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D)).normalize();
                Vec3 up = view.cross(side).normalize();
                double rx = (random.nextDouble() * 2.0D - 1.0D) * 0.6D;
                double ry = (random.nextDouble() * 2.0D - 1.0D) * 0.6D;
                Vec3 dir = view.add(side.scale(rx * spread)).add(up.scale(ry * spread)).normalize();
                fx.puff(hand, Fx.Palette.ICE.deep(), 0.9F, 16, dir.scale(0.12D + random.nextDouble() * 0.12D), false);
            }
            if (heldTicks % 9 == 0) {
                SpellKit.sound(level, hand, SoundEvents.POWDER_SNOW_STEP, 0.6F, 0.7F + level.getRandom().nextFloat() * 0.3F);
            }

            if (heldTicks % pulseEvery(spellLevel) == 0) {
                double cos = Math.cos(Math.toRadians(HALF_ANGLE_DEG));
                AABB box = new AABB(hand, hand.add(view.scale(len))).inflate(len * spread + 0.5D);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                        t -> t.isAlive() && SpellCombat.canHarm(caster, t))) {
                    Vec3 center = target.getBoundingBox().getCenter();
                    Vec3 to = center.subtract(hand);
                    double dist = to.length();
                    if (dist > len + target.getBbWidth() * 0.5D) {
                        continue;
                    }
                    if (dist > 1.5D && view.dot(to.scale(1.0D / dist)) < cos) {
                        continue;
                    }
                    if (level.clip(new ClipContext(hand, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                            CollisionContext.empty())).getType() != HitResult.Type.MISS) {
                        continue;
                    }
                    SpellCombat.damageNoKnockback(level, caster, target, SpellSchool.ICE, pulseDamage(spellLevel), 1);
                    fx.sparks(center, 3, 0.08D, Fx.Palette.ICE.highlight(), 0.08F, 8);
                }
            }
            return true;
        }

        @Override
        protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
            Fx fx = Fx.on(level);
            Vec3 hand = handPoint(caster, 0.9D);
            fx.burst(hand, Fx.Palette.ICE.primary(), 0.8F);
            SpellKit.sound(level, hand, SoundEvents.GLASS_BREAK, 0.5F, 1.8F);
        }
    }

    public static final class Shatter extends Spell {
        public Shatter() {
            super(Folio.id("shatter"), Component.translatable("spell.lamplight.shatter"),
                SpellSchool.ICE, 20, 0, 20 * 8, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.CLENCH; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(28.0D); }

        static float perStack(final int level) { return (float) tierD(level, 1.6, 2.0, 2.5, 3.1, 3.8); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            int stacks = target == null ? 0 : SpellKit.stacks(target, SchoolStatus.CHILL);
            boolean frozen = target != null && Frozen.is(target);
            if (target == null || (stacks == 0 && !frozen)) {
                SpellKit.fail(caster, "shatter.no_chill");
                return;
            }
            SpellKit.consume(target, SchoolStatus.CHILL);
            int effective = Math.max(stacks, frozen ? StackRulesCompat.MAX : 0);
            float damage = perStack(spellLevel) * effective * (frozen ? 1.5F : 1.0F);
            if (frozen) {
                target.removeEffect(FolioEffects.FROZEN);
            }
            Vec3 center = target.getBoundingBox().getCenter();
            SpellCombat.damage(level, caster, target, SpellSchool.ICE, damage, 0);

            Fx fx = Fx.on(level);
            int shards = 8 + effective * 3;
            for (int i = 0; i < shards; i++) {
                Vec3 dir = Fx.randomDirection(level.getRandom());
                fx.tumble(FxSprite.SHARD_ICE, center, i % 3 == 0 ? Fx.Palette.ICE.highlight() : Fx.Palette.ICE.primary(),
                    0.3F + level.getRandom().nextFloat() * 0.35F, 26 + level.getRandom().nextInt(14),
                    dir.scale(0.25D + level.getRandom().nextDouble() * 0.35D).add(0.0D, 0.12D, 0.0D), 0.05F, false);
            }
            fx.burst(center, Fx.Palette.ICE.highlight(), 1.2F + effective * 0.12F);
            fx.shockwave(center, Fx.Palette.ICE.primary(), 2.5F + effective * 0.25F);
            fx.slash(FxSprite.STAR6, center, caster.getViewVector(1.0F), 0.0F, Fx.Palette.ICE.highlight(), 3.0F, 8);
            SpellKit.sound(level, center, SoundEvents.GLASS_BREAK, 1.4F, 0.8F);
            SpellKit.sound(level, center, SoundEvents.AMETHYST_BLOCK_BREAK, 1.2F, 1.4F);
            SpellKit.sound(level, center, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.5F);
        }
    }

    private static final class StackRulesCompat {
        static final int MAX = 10;
    }

    public static final class ColdSnap extends ChargeSpell {
        private static final int CHARGE = 50;

        public ColdSnap() {
            super(Folio.id("cold_snap"), Component.translatable("spell.lamplight.cold_snap"),
                SpellSchool.ICE, 28, 20 * 18, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public int maxChargeTicks() { return CHARGE; }
        @Override public int maxHoldTicks() { return CHARGE + 20; }

        static double maxRadius(final int level) { return tierD(level, 4.0, 5.0, 6.0, 7.0, 8.5); }
        static int bonusStacks(final int level) { return tier(level, 1, 2, 2, 3, 4); }
        static float damage(final int level) { return (float) tierD(level, 3.0, 4.0, 5.5, 7.0, 9.0); }

        private static float progress(final int held) { return Mth.clamp(held / (float) CHARGE, 0.0F, 1.0F); }

        @Override
        public void chargeStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin) {
            SpellKit.sound(level, caster, SoundEvents.POWDER_SNOW_PLACE, 1.0F, 0.5F);
        }

        @Override
        public boolean chargeTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int held) {
            int spellLevel = levelOf(source);
            float p = progress(held);
            double radius = Mth.lerp(p, 1.5D, maxRadius(spellLevel));
            Fx fx = Fx.on(level);
            Vec3 feet = caster.position().add(0.0D, 0.08D, 0.0D);
            Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
            if (held % 5 == 0) {
                fx.ring(FxSprite.RING_THIN, feet, up, Fx.Palette.ICE.primary(), (float) radius, 6);
            }
            if (held % 10 == 0) {
                fx.glyph(FxSprite.RING_RUNIC, feet, up, Fx.Palette.ICE.deep(), (float) radius * 0.8F, 12);
            }
            Vec3 hand = handPoint(caster, 0.75D);
            fx.glow(hand, Fx.Palette.ICE.highlight(), 0.4F + p * 0.9F, 3, Vec3.ZERO);
            if (held % 2 == 0) {
                double a = held * 0.6D;
                Vec3 orbit = hand.add(Math.cos(a) * 0.3D * (0.5D + p), Math.sin(a * 1.3D) * 0.2D, Math.sin(a) * 0.3D * (0.5D + p));
                fx.tumble(FxSprite.SNOWFLAKE, orbit, Fx.Palette.ICE.highlight(), 0.25F, 8, Vec3.ZERO, 0.0F, true);
            }
            if (held == CHARGE) {
                fx.burst(hand, Fx.Palette.ICE.highlight(), 1.2F);
                fx.ring(FxSprite.RING_SOFT, feet, up, Fx.Palette.ICE.highlight(), (float) radius + 1.0F, 8);
                SpellKit.sound(level, caster, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.8F);
            }
            if (held % 8 == 0) {
                SpellKit.sound(level, caster, SoundEvents.AMETHYST_BLOCK_CHIME, 0.4F + p * 0.5F, 0.6F + p);
            }
            return true;
        }

        @Override
        public void chargeRelease(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int held) {
            int spellLevel = levelOf(source);
            float p = progress(held);
            double radius = Mth.lerp(p, 1.5D, maxRadius(spellLevel));
            boolean full = held >= CHARGE;
            int chill = 2 + (full ? bonusStacks(spellLevel) : 0);
            float damage = damage(spellLevel) * (0.35F + 0.65F * p);
            Vec3 origin3 = caster.position();
            for (LivingEntity target : SpellCombat.harmableNear(level, caster, origin3, radius)) {
                SpellCombat.damage(level, caster, target, SpellSchool.ICE, damage, chill);
                SpellCombat.shove(target, origin3, 0.5D + p * 0.5D, 0.25D);
                Fx.on(level).sparks(target.getBoundingBox().getCenter(), 6, 0.15D, Fx.Palette.ICE.highlight(), 0.1F, 10);
            }

            Fx fx = Fx.on(level);
            Vec3 feet = origin3.add(0.0D, 0.1D, 0.0D);
            Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
            fx.flash(feet.add(0.0D, 0.6D, 0.0D), 0xFFFFFFFF, 4.0F + (float) radius * 0.5F, 6);
            fx.shockwave(feet, Fx.Palette.ICE.primary(), (float) radius * 1.1F);
            fx.ring(FxSprite.RING_THIN, feet, up, Fx.Palette.ICE.highlight(), (float) radius, 10);
            fx.glyph(FxSprite.RING_RUNIC, feet, up, Fx.Palette.ICE.primary(), (float) radius, 36);
            level.sendParticles(new com.aura.lamplight.folio.particle.BlastwaveParticleOptions((float) radius * 0.75F),
                origin3.x, origin3.y + 0.1D, origin3.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            int spikes = 10 + (int) (radius * 5.0D);
            for (int i = 0; i < spikes; i++) {
                double ang = level.getRandom().nextDouble() * Math.PI * 2.0D;
                double dist = radius * Math.sqrt(level.getRandom().nextDouble());
                Vec3 at = origin3.add(Math.cos(ang) * dist, 0.1D, Math.sin(ang) * dist);
                fx.tumble(FxSprite.SHARD_ICE, at, Fx.Palette.ICE.primary(), 0.5F + level.getRandom().nextFloat() * 0.6F, 20,
                    new Vec3(0.0D, 0.12D + level.getRandom().nextDouble() * 0.12D, 0.0D), 0.02F, false);
            }
            fx.aura(feet.add(0.0D, 0.3D, 0.0D), radius, 18 + (int) (radius * 4.0D), Fx.Palette.ICE.highlight(), 0.5F, 0.06D);
            SpellKit.sound(level, origin3, SoundEvents.GLASS_BREAK, 1.5F, 0.6F);
            SpellKit.sound(level, origin3, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4F, 0.7F);
            SpellKit.sound(level, origin3, SoundEvents.PLAYER_HURT_FREEZE, 1.0F, 1.2F);
            if (full) {
                SpellKit.sound(level, origin3, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.8F);
            }
        }

        @Override
        public void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
        }
    }
}
