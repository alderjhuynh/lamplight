package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.particle.BlastwaveParticleOptions;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.folio.particle.ModParticles;
import com.aura.lamplight.folio.sound.FolioSounds;
import com.mojang.math.Transformation;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class FlameSpells {
    private FlameSpells() {}

    public static final Spell CINDER_VOLLEY = Spells.register(new CinderVolley());
    public static final Spell IGNITION = Spells.register(new Ignition());
    public static final Spell METEOR = Spells.register(new Meteor());
    public static final Spell RING_OF_CINDERS = Spells.register(new RingOfCinders());

    public static void init() {
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static Vec3 hand(final Player caster, final boolean left) {
        Vec3 view = SpellAim.direction(caster, 1.0F);
        Vec3 side = view.cross(UP).normalize().scale(left ? -0.35D : 0.35D);
        return caster.getEyePosition().add(view.scale(0.7D)).add(side).add(0.0D, -0.32D, 0.0D);
    }

    public static final class CinderVolley extends MultiCastSpell {
        public CinderVolley() {
            super(Folio.id("cinder_volley"), Component.translatable("spell.lamplight.cinder_volley"),
                SpellSchool.FLAME, 18, 20 * 12, true, 4, 20 * 3);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.PALM; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(34.0D).withCone(0.95D, 22.0D); }
        @Override public int casts(final int level) { return tier(level, 4, 5, 6, 7, 8); }
        static int burn(final int level) { return tier(level, 1, 1, 2, 2, 3); }
        static float damage(final int level) { return (float) tierD(level, 1.5, 2.0, 2.5, 3.0, 4.0); }

        @Override
        public void castAt(final ServerLevel level, final Player caster, final ItemStack source, final int index) {
            int spellLevel = levelOf(source);
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            Vec3 from = hand(caster, (index & 1) == 1);
            Vec3 to = target != null ? target.getBoundingBox().getCenter() : SpellCombat.aimPoint(level, caster, 34.0D);
            Fx fx = Fx.on(level);
            Vec3 dir = to.subtract(from).normalize();
            fx.beam(FxSprite.BEAM_SOFT, from, to, Fx.Palette.FLAME.primary(), 0.22F, 4);
            fx.beam(FxSprite.BEAM_SOFT, from, to, Fx.Palette.FLAME.highlight(), 0.09F, 3);
            double length = to.distanceTo(from);
            for (int i = 0; i < Math.min(12, (int) length); i++) {
                Vec3 p = from.add(dir.scale(length * i / Math.min(12, (int) length)));
                fx.glow(p, i % 2 == 0 ? Fx.Palette.FLAME.primary() : Fx.Palette.FLAME.deep(), 0.3F, 8 + i % 4,
                    new Vec3(0.0D, 0.02D, 0.0D));
            }
            fx.flash(from, Fx.Palette.FLAME.highlight(), 1.1F, 3);
            fx.sparkCone(from, dir, 0.2D, 4, 0.3D, Fx.Palette.FLAME.primary(), 0.08F, 6);
            SpellKit.sound(level, from, SoundEvents.BLAZE_SHOOT, 0.55F, 1.5F + index * 0.07F);
            SpellKit.sound(level, from, SoundEvents.FIRECHARGE_USE, 0.4F, 1.9F);
            if (target == null) {
                fx.burst(to, Fx.Palette.FLAME.primary(), 0.5F);
                return;
            }
            SpellCombat.damage(level, caster, target, SpellSchool.FLAME, damage(spellLevel), burn(spellLevel));
            fx.burst(to, Fx.Palette.FLAME.highlight(), 0.8F);
            fx.sparks(to, 8, 0.2D, Fx.Palette.FLAME.primary(), 0.1F, 10);
            SpellKit.sound(level, to, SoundEvents.GENERIC_BURN, 0.5F, 1.4F);
        }
    }

    public static final class Ignition extends Spell {
        public Ignition() {
            super(Folio.id("ignition"), Component.translatable("spell.lamplight.ignition"),
                SpellSchool.FLAME, 20, 0, 20 * 9, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.CLENCH; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(30.0D); }
        static float perStack(final int level) { return (float) tierD(level, 1.3, 1.7, 2.1, 2.6, 3.3); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            int stacks = target == null ? 0 : SpellKit.consume(target, SchoolStatus.BURN);
            if (target == null || stacks == 0) {
                SpellKit.fail(caster, "ignition.no_burn");
                return;
            }
            Vec3 c = target.getBoundingBox().getCenter();
            float damage = perStack(spellLevel) * stacks;
            SpellCombat.damage(level, caster, target, SpellSchool.FLAME, damage, 0);
            double radius = 1.5D + stacks * 0.25D;
            for (LivingEntity near : SpellCombat.harmableNear(level, caster, c, radius)) {
                if (near != target) {
                    SpellCombat.damage(level, caster, near, SpellSchool.FLAME, damage * 0.25F, 1);
                    SpellCombat.shove(near, c, 0.4D, 0.2D);
                }
            }
            Fx fx = Fx.on(level);
            float size = 0.8F + stacks * 0.18F;
            fx.burst(c, Fx.Palette.FLAME.highlight(), size * 1.4F);
            fx.shockwave(c.subtract(0.0D, target.getBbHeight() * 0.45D, 0.0D), Fx.Palette.FLAME.primary(), (float) radius * 1.4F);
            fx.ring(FxSprite.RING_THIN, c, caster.getViewVector(1.0F), Fx.Palette.FLAME.highlight(), size * 2.0F, 8);
            fx.sparks(c, 10 + stacks * 3, 0.4D, Fx.Palette.FLAME.primary(), 0.14F, 14);
            for (int i = 0; i < 4 + stacks / 2; i++) {
                fx.puff(c, 0x2A2420, 1.0F, 20, Fx.randomDirection(level.getRandom()).scale(0.12D).add(0.0D, 0.05D, 0.0D), false);
            }
            if (stacks >= 6) {
                level.sendParticles(new BlastwaveParticleOptions(0.8F + stacks * 0.12F), c.x, target.getY() + 0.1D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            SpellKit.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 0.8F + stacks * 0.05F, 1.3F);
            SpellKit.sound(level, c, SoundEvents.FIRECHARGE_USE, 1.0F, 0.6F);
            SpellKit.sound(level, c, SoundEvents.BLAZE_SHOOT, 0.8F, 0.6F);
        }
    }

    private static final Map<UUID, Vec3> METEOR_AIM = new HashMap<>();

    public static final class Meteor extends ChargeSpell {
        private static final int CHARGE = 60;

        public Meteor() {
            super(Folio.id("meteor"), Component.translatable("spell.lamplight.meteor"),
                SpellSchool.FLAME, 32, 20 * 22, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public int maxChargeTicks() { return CHARGE; }
        @Override public int maxHoldTicks() { return CHARGE + 20; }
        static double maxRadius(final int level) { return tierD(level, 3.5, 4.5, 5.5, 6.5, 8.0); }
        static float maxDamage(final int level) { return (float) tierD(level, 16.0, 22.0, 30.0, 40.0, 55.0); }

        private static float progress(final int held) { return Mth.clamp(held / (float) CHARGE, 0.0F, 1.0F); }

        @Override
        public void chargeStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin) {
            SpellKit.sound(level, caster, SoundEvents.BLAZE_AMBIENT, 1.0F, 0.5F);
        }

        @Override
        public boolean chargeTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int held) {
            int spellLevel = levelOf(source);
            float p = progress(held);
            Vec3 aim = SpellCombat.aimPoint(level, caster, 44.0D);
            METEOR_AIM.put(caster.getUUID(), aim);
            double radius = Mth.lerp(p, 1.8D, maxRadius(spellLevel));
            Fx fx = Fx.on(level);
            Vec3 hand = caster.getEyePosition().add(SpellAim.direction(caster, 1.0F).scale(0.8D)).add(0.0D, -0.3D, 0.0D);
            fx.glow(hand, Fx.Palette.FLAME.primary(), 0.5F + p * 0.9F, 3, Vec3.ZERO);
            fx.glow(hand, Fx.Palette.FLAME.highlight(), 0.25F + p * 0.5F, 3, Vec3.ZERO);
            if (held % 2 == 0) {
                fx.sprite(FxSprite.SPARKLE, hand.add(Fx.randomDirection(level.getRandom()).scale(0.25D)), Fx.Palette.FLAME.highlight(), 0.2F, 6, Vec3.ZERO, 0.0F);
            }
            if (held % 4 == 0) {
                fx.ring(FxSprite.RING_THIN, aim.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.FLAME.primary(), (float) radius, 6);
                fx.glyph(FxSprite.GLYPH_ARCANE, aim.add(0.0D, 0.08D, 0.0D), UP, Fx.Palette.FLAME.deep(), (float) radius * 0.9F, 8);
                fx.aura(aim, radius, 2, Fx.Palette.FLAME.primary(), 0.3F, 0.08D);
            }
            if (held == CHARGE) {
                fx.ring(FxSprite.RING_SOFT, aim.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.FLAME.highlight(), (float) radius + 1.0F, 8);
                SpellKit.sound(level, caster, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.6F);
            }
            if (held % 10 == 0) {
                SpellKit.sound(level, hand, SoundEvents.FIRE_AMBIENT, 0.6F + p * 0.6F, 0.7F + p * 0.6F);
            }
            return true;
        }

        @Override
        public void chargeRelease(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int held) {
            int spellLevel = levelOf(source);
            float p = progress(held);
            Vec3 target = METEOR_AIM.remove(caster.getUUID());
            if (target == null) {
                target = SpellCombat.aimPoint(level, caster, 44.0D);
            }
            double radius = Mth.lerp(p, 1.8D, maxRadius(spellLevel));
            float damage = maxDamage(spellLevel) * (0.35F + 0.65F * p);
            Vec3 impact = target;
            Vec3 start = impact.add(10.0D, 48.0D, 6.0D);
            float size = (float) (0.9D + radius * 0.32D);
            Fx fx = Fx.on(level);
            SpellKit.sound(level, caster, SoundEvents.GHAST_SHOOT, 1.3F, 0.5F);
            SpellKit.sound(level, impact, SoundEvents.FIRE_EXTINGUISH, 1.5F, 0.4F);
            int travel = 26;
            int[] age = {0};
            Display.BlockDisplay rock = spawnRock(level, start, size);
            SpellKit.every(0, () -> {
                age[0]++;
                double t = Math.min(1.0D, age[0] / (double) travel);
                double e = t * t;
                Vec3 pos = start.lerp(impact, e);
                Vec3 dir = impact.subtract(start).normalize();
                moveRock(rock, pos, size, age[0]);
                fx.glow(pos, Fx.Palette.FLAME.primary(), size * 2.2F, 5, Vec3.ZERO);
                fx.puff(pos.subtract(dir.scale(size * 0.6D)), 0xFF6A1A, size * 1.6F, 10, dir.scale(-0.2D), true);
                fx.puff(pos.subtract(dir.scale(size)), 0x2A1E1A, size * 1.8F, 18, dir.scale(-0.1D), false);
                fx.sparks(pos, 2, 0.2D, Fx.Palette.FLAME.highlight(), 0.12F, 8);
                if (age[0] % 3 == 0) {
                    fx.ring(FxSprite.RING_THIN, impact.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.FLAME.highlight(), (float) radius * (float) (1.0D - t * 0.5D), 4);
                }
                if (t < 1.0D) {
                    return true;
                }
                if (rock != null) {
                    rock.discard();
                }
                land(level, caster, impact, radius, damage, size);
                return false;
            });
        }

        private static Display.BlockDisplay spawnRock(final ServerLevel level, final Vec3 at, final float size) {
            Display.BlockDisplay rock = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
            if (rock == null) {
                return null;
            }
            rock.setBlockState(Blocks.MAGMA_BLOCK.defaultBlockState());
            rock.setBrightnessOverride(Brightness.FULL_BRIGHT);
            rock.setViewRange(4.0F);
            rock.setNoGravity(true);
            rock.setInvulnerable(true);
            rock.setPosRotInterpolationDuration(2);
            rock.setTransformationInterpolationDuration(2);
            rock.setPos(at.x, at.y, at.z);
            applyRockTransform(rock, size, 0);
            level.addFreshEntity(rock);
            return rock;
        }

        private static void applyRockTransform(final Display.BlockDisplay rock, final float size, final int age) {
            float edge = size * 2.0F;
            Quaternionf spin = new Quaternionf().rotationXYZ(age * 0.11F, age * 0.17F, age * 0.07F);
            Vector3f centre = new Vector3f(-edge / 2.0F, -edge / 2.0F, -edge / 2.0F).rotate(spin);
            rock.setTransformation(new Transformation(centre, spin, new Vector3f(edge, edge, edge), null));
            rock.setTransformationInterpolationDelay(0);
        }

        private static void moveRock(final Display.BlockDisplay rock, final Vec3 pos, final float size, final int age) {
            if (rock == null || rock.isRemoved()) {
                return;
            }
            rock.setPos(pos.x, pos.y, pos.z);
            applyRockTransform(rock, size, age);
        }

        private static void land(final ServerLevel level, final Player caster, final Vec3 impact, final double radius, final float damage, final float size) {
            Fx fx = Fx.on(level);
            double fbSpread = 0.25D + radius * 0.3D;
            Vec3 fb = impact.add(0.0D, 0.6D, 0.0D);
            level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 1.0F, 0.65F, 0.25F), fb.x, fb.y, fb.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, fb.x, fb.y, fb.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(ParticleTypes.FLAME, fb.x, fb.y, fb.z, 30 + (int) (radius * 22.0D), fbSpread, fbSpread, fbSpread, 0.12D);
            level.sendParticles(ParticleTypes.LAVA, fb.x, fb.y, fb.z, 8 + (int) (radius * 5.0D), fbSpread, fbSpread, fbSpread, 0.0D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, fb.x, fb.y, fb.z, 10 + (int) (radius * 6.0D), fbSpread * 0.9D, fbSpread * 0.6D, fbSpread * 0.9D, 0.035D);
            level.sendParticles(ParticleTypes.SMOKE, fb.x, fb.y, fb.z, 12 + (int) (radius * 8.0D), fbSpread * 1.3D, fbSpread * 0.8D, fbSpread * 1.3D, 0.02D);
            level.sendParticles(ModParticles.FIERY_SMOKE, fb.x, fb.y, fb.z, 10 + (int) (radius * 6.0D), fbSpread * 0.9D, fbSpread * 0.6D, fbSpread * 0.9D, 0.04D);
            level.playSound(null, fb.x, fb.y, fb.z, FolioSounds.FIREBALL_IMPACT_HEAVY, SoundSource.PLAYERS, 5.0F, 0.85F + level.getRandom().nextFloat() * 0.1F);
            fx.flash(impact.add(0.0D, 0.6D, 0.0D), 0xFFFFFFFF, (float) radius * 3.0F, 8);
            fx.burst(impact.add(0.0D, 0.8D, 0.0D), Fx.Palette.FLAME.highlight(), (float) radius * 0.7F);
            fx.shockwave(impact.add(0.0D, 0.1D, 0.0D), Fx.Palette.FLAME.primary(), (float) radius * 2.0F);
            fx.ring(FxSprite.RING_THIN, impact.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.FLAME.highlight(), (float) radius * 1.6F, 12);
            fx.glyph(FxSprite.GLYPH_ARCANE, impact.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.FLAME.deep(), (float) radius, 50);
            level.sendParticles(new BlastwaveParticleOptions(1.4F + (float) radius * 0.75F), impact.x, impact.y + 0.1D, impact.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            fx.sparks(impact.add(0.0D, 0.5D, 0.0D), 36, 0.7D, Fx.Palette.FLAME.primary(), 0.14F, 18);
            for (int i = 0; i < 14; i++) {
                fx.tumble(FxSprite.STONE_CHIP, impact.add(0.0D, 0.4D, 0.0D), i % 2 == 0 ? 0x3A2A24 : 0xFF8A2E, 0.35F, 30,
                    Fx.randomDirection(level.getRandom()).scale(0.4D).add(0.0D, 0.35D, 0.0D), 0.08F, i % 2 == 1);
            }
            for (int i = 0; i < 6; i++) {
                fx.puff(impact.add(0.0D, 0.5D, 0.0D), 0x2A2420, 2.4F, 34, Fx.randomDirection(level.getRandom()).scale(0.1D).add(0.0D, 0.06D, 0.0D), false);
            }
            for (LivingEntity target : SpellCombat.harmableNear(level, caster, impact, radius)) {
                double d = Math.sqrt(target.distanceToSqr(impact));
                float falloff = (float) (1.0D - 0.5D * Math.min(1.0D, d / radius));
                SpellCombat.damage(level, caster, target, SpellSchool.FLAME, damage * falloff, 4);
                SpellCombat.shove(target, impact, 0.9D, 0.5D);
            }
        }

        @Override
        public void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
            METEOR_AIM.remove(caster.getUUID());
        }
    }

    public static final class RingOfCinders extends Spell {
        public RingOfCinders() {
            super(Folio.id("ring_of_cinders"), Component.translatable("spell.lamplight.ring_of_cinders"),
                SpellSchool.FLAME, 24, 0, 20 * 26, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.NOVA; }
        static int duration(final int level) { return tier(level, 20 * 8, 20 * 10, 20 * 12, 20 * 15, 20 * 18); }
        static double radius(final int level) { return tierD(level, 3.0, 3.5, 4.0, 4.5, 5.5); }
        static float damage(final int level) { return (float) tierD(level, 1.5, 2.0, 2.8, 3.6, 4.6); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            double radius = radius(spellLevel);
            Fx fx = Fx.on(level);
            Vec3 feet = player.position().add(0.0D, 0.1D, 0.0D);
            fx.flash(player.position().add(0.0D, 1.0D, 0.0D), Fx.Palette.FLAME.highlight(), 4.0F, 6);
            fx.shockwave(feet, Fx.Palette.FLAME.primary(), (float) radius * 1.4F);
            fx.glyph(FxSprite.GLYPH_ARCANE, feet, UP, Fx.Palette.FLAME.primary(), (float) radius, duration(spellLevel));
            level.sendParticles(new BlastwaveParticleOptions((float) radius * 0.8F), player.getX(), player.getY() + 0.1D, player.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            SpellKit.sound(level, player, SoundEvents.BLAZE_SHOOT, 1.2F, 0.6F);
            SpellKit.sound(level, player, SoundEvents.FIRECHARGE_USE, 1.2F, 0.7F);
            TimedBuffs.start(player, this, spellLevel, duration(spellLevel), true, new TimedBuffs.Listener() {
                @Override
                public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                    int t = p.tickCount;
                    Vec3 c = p.position();
                    int points = 10;
                    for (int i = 0; i < points; i++) {
                        double a = t * 0.12D + i * Math.PI * 2.0D / points;
                        Vec3 at = c.add(Math.cos(a) * radius, 0.15D, Math.sin(a) * radius);
                        fx.glow(at, i % 2 == 0 ? Fx.Palette.FLAME.primary() : Fx.Palette.FLAME.highlight(), 0.5F, 4,
                            new Vec3(0.0D, 0.05D, 0.0D));
                        if (i % 3 == t % 3) {
                            fx.puff(at.add(0.0D, 0.3D, 0.0D), Fx.Palette.FLAME.deep(), 0.9F, 8, new Vec3(0.0D, 0.07D, 0.0D), true);
                        }
                    }
                    if (t % 20 == 0) {
                        fx.ring(FxSprite.RING_THIN, c.add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.FLAME.primary(), (float) radius, 8);
                        SpellKit.sound(level, p, SoundEvents.FIRE_AMBIENT, 0.8F, 0.8F);
                    }
                    if (t % 8 == 0) {
                        for (LivingEntity target : SpellCombat.harmableNear(level, p, c, radius + 1.0D)) {
                            double d = target.position().subtract(c).horizontalDistance();
                            if (Math.abs(d - radius) <= 1.0D && Math.abs(target.getY() - c.y) < 3.0D) {
                                SpellCombat.damage(level, p, target, SpellSchool.FLAME, damage(spellLevel), 1);
                                fx.burst(target.getBoundingBox().getCenter(), Fx.Palette.FLAME.primary(), 0.5F);
                                SpellCombat.shove(target, c, 0.35D, 0.1D);
                            }
                        }
                    }
                }

                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                    fx.ring(FxSprite.RING_SOFT, p.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.FLAME.deep(), (float) radius, 10);
                    fx.sparks(p.position().add(0.0D, 0.3D, 0.0D), 14, 0.2D, Fx.Palette.FLAME.primary(), 0.1F, 12);
                    SpellKit.sound(level, p, SoundEvents.FIRE_EXTINGUISH, 0.8F, 1.2F);
                }
            });
        }
    }
}
