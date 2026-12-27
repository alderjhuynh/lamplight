package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.PhantomSlashPayload;
import com.aura.lamplight.folio.server.BloodveilState;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

public final class PhantomSlashSpell extends Spell {

    private static final double START_AHEAD = 1.5D;
    private static final double PATH_WIDTH = 0.9D;
    private static final double REACH = 3.2D;
    private static final double LEASH = 4.0D;
    private static final double FOLLOW_RANGE = 24.0D;
    private static final double DASH_PER_TICK = 2.5D;
    private static final int FOLLOW_WINDOW = 20 * 3;
    private static final int FIRST_CUT = 3;
    private static final int SECOND_CUT = 7;

    public PhantomSlashSpell() {
        super(Folio.id("phantom_slash"), Component.translatable("spell.lamplight.phantom_slash"),
            SpellSchool.WIND, 18, 0, 20 * 10, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.SLASH; }
    @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(range(level)); }

    static float damage(final int level) { return (float) tierD(level, 6.0, 7.0, 8.0, 9.5, 12.0); }
    static float followDamage(final int level) { return (float) tierD(level, 5.0, 6.5, 8.0, 9.5, 12.0); }
    static double range(final int level) { return tierD(level, 12.0, 13.0, 14.0, 15.0, 16.0); }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        int spellLevel = levelOf(sourceItem);
        LivingEntity target = SpellTargeting.resolve(level, player, targeting(spellLevel));
        if (target == null || target.isInvisibleTo(player)) {
            SpellKit.fail(player, "phantom_slash.no_target");
            return;
        }

        Vec3 feet = player.position();
        float yaw = PhantomPath.yaw(feet, target.position(), player.getYRot());
        Vec3 ahead = feet.add(forward(yaw).scale(Math.min(START_AHEAD, feet.distanceTo(target.position()) * 0.5D)));
        Vec3 from = level.noCollision(player, player.getDimensions(net.minecraft.world.entity.Pose.STANDING)
            .makeBoundingBox(ahead)) ? ahead : feet;
        Vec3 to = PhantomPath.destination(level, player, from, target);

        send(player, new PhantomSlashPayload(player.getId(), from, to, PhantomPath.yaw(from, target.position(), yaw),
            player.getMainArm() == HumanoidArm.LEFT, target.getId(), false));

        FolioCastHandler.FollowUp follow = FolioCastHandler.holdFollowUp(player, this, spellLevel, PhantomTimeline.END);
        double leash = range(spellLevel) + LEASH;

        SpellKit.sound(level, from, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9F, 1.4F);
        SpellKit.sound(level, from, SoundEvents.BREEZE_INHALE, 0.8F, 1.8F);
        SpellKit.later(PhantomTimeline.FORMED, () -> {
            SpellKit.sound(level, from, SoundEvents.BREEZE_JUMP, 1.0F, 1.5F);
            SpellKit.sound(level, from, SoundEvents.WIND_CHARGE_THROW, 0.9F, 1.3F);
        });
        SpellKit.later(PhantomTimeline.STRIKE, () -> {
            if (!player.isAlive() || player.isRemoved() || player.level() != level) {
                if (follow != null) {
                    FolioCastHandler.endFollowUp(player, follow);
                }
                return;
            }
            boolean tracked = reachable(level, player, target, from, leash);
            Vec3 end = tracked ? PhantomPath.destination(level, player, from, target) : to;
            float facing = PhantomPath.yaw(end, target.position(), PhantomPath.yaw(from, end, yaw));
            Set<LivingEntity> hit = new HashSet<>();
            Vec3 path = end.subtract(from);
            int samples = Math.max(1, (int) Math.ceil(path.length() / 0.75D));
            for (int i = 0; i <= samples; i++) {
                Vec3 at = from.add(path.scale(i / (double) samples)).add(0.0D, 0.9D, 0.0D);
                hit.addAll(SpellCombat.harmableNear(level, player, at, PATH_WIDTH));
            }
            Set<LivingEntity> struck = slash(level, player, end, forward(facing), hit, damage(spellLevel), 1, true);
            SpellKit.later(PhantomTimeline.FADE - PhantomTimeline.STRIKE,
                () -> SpellKit.sound(level, end, SoundEvents.BREEZE_SLIDE, 0.7F, 1.6F));

            if (follow == null) {
                return;
            }
            if (struck.isEmpty()) {
                FolioCastHandler.endFollowUp(player, follow);
                return;
            }
            LivingEntity mark = struck.contains(target) ? target : struck.iterator().next();
            FolioCastHandler.openFollowUp(player, follow, FOLLOW_WINDOW, p -> lunge(p, mark, end, spellLevel));
            SpellKit.sound(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.6F);
        });
    }

    private static boolean reachable(final ServerLevel level, final ServerPlayer player, final LivingEntity target,
                                     final Vec3 from, final double reach) {
        return target.isAlive() && !target.isRemoved() && target.level() == level
            && target.position().distanceToSqr(from) <= reach * reach
            && SpellCombat.canHarm(player, target) && !BloodveilState.isVeiled(target);
    }

    private static boolean lunge(final ServerPlayer player, final LivingEntity mark, final Vec3 spot,
                                 final int spellLevel) {
        ServerLevel level = player.level();
        Vec3 start = player.position();
        boolean tracked = reachable(level, player, mark, start, FOLLOW_RANGE);
        Vec3 first = tracked ? PhantomPath.destination(level, player, start, mark) : spot;
        if (first.distanceTo(start) > FOLLOW_RANGE) {
            SpellKit.fail(player, "phantom_slash.too_far");
            return false;
        }
        player.stopRiding();
        int ticks = Mth.clamp((int) Math.ceil(first.distanceTo(start) / DASH_PER_TICK), 3, 8);
        WindSpells.graceFall(player, 20 * 3);
        SpellKit.sound(level, start, SoundEvents.BREEZE_JUMP, 1.0F, 1.2F);
        SpellKit.sound(level, start, SoundEvents.WIND_CHARGE_BURST.value(), 0.9F, 1.5F);

        play(player, "cast_phantom_slash_dash");

        Vec3[] planned = {start};
        Vec3[] goal = {first};
        int[] age = {0};
        SpellKit.every(0, () -> {
            if (!player.isAlive() || player.isRemoved() || player.level() != level
                || com.aura.lamplight.folio.effect.Frozen.is(player)
                || com.aura.lamplight.arcanum.server.StunHandler.isStunned(player)) {
                return false;
            }
            if (age[0] < ticks) {
                if (reachable(level, player, mark, start, FOLLOW_RANGE)) {
                    goal[0] = PhantomPath.destination(level, player, start, mark);
                }
                Vec3 step = goal[0].subtract(planned[0]).scale(1.0D / (ticks - age[0]));
                planned[0] = planned[0].add(step);
                push(player, step);
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.4D), player.getZ(),
                    4, 0.2D, 0.3D, 0.2D, 0.02D);
            } else if (age[0] == ticks) {
                push(player, Vec3.ZERO);
            } else if (age[0] >= ticks + 2) {
                Vec3 at = player.position().distanceTo(goal[0]) < LEASH ? goal[0] : player.position();
                float facing = PhantomPath.yaw(at, reachable(level, player, mark, start, FOLLOW_RANGE + LEASH)
                    ? mark.position() : goal[0].add(goal[0].subtract(start)), player.getYRot());
                crossCut(player, at, facing, spellLevel);
                return false;
            }
            age[0]++;
            return true;
        });
        return true;
    }

    private static void crossCut(final ServerPlayer player, final Vec3 at, final float facing, final int spellLevel) {
        ServerLevel level = player.level();
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        PlayerAnimationTracker.release(player, Puppeteer.id(mirrored(player, "cast_phantom_slash_dash")));
        play(player, "cast_phantom_slash_cross");
        float half = followDamage(spellLevel) * 0.5F;
        SpellKit.later(FIRST_CUT, () -> cut(level, player, at, facing, left, half, 1, false));
        SpellKit.later(SECOND_CUT, () -> cut(level, player, at, facing, !left, half, 0, true));
    }

    private static void cut(final ServerLevel level, final ServerPlayer player, final Vec3 at, final float facing,
                            final boolean leftward, final float damage, final int stacks, final boolean knockback) {
        if (!player.isAlive() || player.isRemoved() || player.level() != level
            || com.aura.lamplight.folio.effect.Frozen.is(player)
            || com.aura.lamplight.arcanum.server.StunHandler.isStunned(player)) {
            return;
        }
        send(player, new PhantomSlashPayload(player.getId(), at, at, facing, leftward, -1, true));
        slash(level, player, at, forward(facing), new HashSet<>(), damage, stacks, knockback);
    }

    private static String mirrored(final ServerPlayer player, final String name) {
        return player.getMainArm() == HumanoidArm.LEFT ? name + "_mirrored" : name;
    }

    private static void play(final ServerPlayer player, final String name) {
        PlayerAnimationTracker.playOnce(player, Puppeteer.id(mirrored(player, name)));
    }

    private static void push(final ServerPlayer player, final Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
    }

    private static Vec3 forward(final float yaw) {
        double rad = Math.toRadians(yaw);
        return new Vec3(-Math.sin(rad), 0.0D, Math.cos(rad));
    }

    private static void send(final ServerPlayer player, final PhantomSlashPayload payload) {
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
        ServerPlayNetworking.send(player, payload);
    }

    private static Set<LivingEntity> slash(final ServerLevel level, final ServerPlayer player, final Vec3 at,
                                           final Vec3 facing, final Set<LivingEntity> hit, final float damage,
                                           final int stacks, final boolean knockback) {
        Vec3 chest = at.add(0.0D, 1.1D, 0.0D);
        for (LivingEntity target : SpellCombat.harmableNear(level, player, chest, REACH)) {
            Vec3 offset = target.getBoundingBox().getCenter().subtract(chest);
            Vec3 flat = new Vec3(offset.x, 0.0D, offset.z);
            boolean inArc = flat.lengthSqr() < 1.0D || flat.normalize().dot(facing) > -0.3D;
            if (inArc && SpellCombat.hasLineOfSight(level, chest, target)) {
                hit.add(target);
            }
        }

        Set<LivingEntity> struck = new HashSet<>();
        for (LivingEntity target : hit) {
            boolean hurt = knockback
                ? SpellCombat.damage(level, player, target, SpellSchool.WIND, damage, stacks)
                : SpellCombat.damageNoKnockback(level, player, target, SpellSchool.WIND, damage, stacks);
            if (hurt) {
                struck.add(target);
                if (knockback) {
                    SpellCombat.shove(target, at.subtract(facing), 0.8D, 0.3D);
                }
                Vec3 c = target.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 10, 0.25D, 0.35D, 0.25D, 0.35D);
                level.sendParticles(ParticleTypes.SMALL_GUST, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }

        SpellKit.sound(level, chest, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.7F);
        SpellKit.sound(level, chest, SoundEvents.BREEZE_SHOOT, 1.0F, 1.4F);
        SpellKit.sound(level, chest, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.9F, 1.5F);
        if (!struck.isEmpty()) {
            SpellKit.sound(level, chest, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.9F);
        }
        return struck;
    }
}
