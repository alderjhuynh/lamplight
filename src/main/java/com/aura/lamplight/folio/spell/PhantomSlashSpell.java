package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.PhantomSlashPayload;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class PhantomSlashSpell extends Spell {

    private static final double START_AHEAD = 1.5D;
    private static final double STEP = 0.25D;
    private static final double STOP_SHORT = 1.5D;
    private static final double PATH_WIDTH = 0.9D;
    private static final double REACH = 3.2D;

    public PhantomSlashSpell() {
        super(Folio.id("phantom_slash"), Component.translatable("spell.lamplight.phantom_slash"),
            SpellSchool.WIND, 16, 0, 20 * 9, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.SLASH; }

    static float damage(final int level) { return (float) tierD(level, 5.0, 6.0, 7.5, 9.0, 11.0); }
    static double range(final int level) { return tierD(level, 5.0, 6.0, 7.0, 8.0, 9.0); }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        int spellLevel = levelOf(sourceItem);
        double range = range(spellLevel);

        Vec3 view = SpellAim.direction(player, 1.0F);
        Vec3 dir = new Vec3(view.x, 0.0D, view.z);
        double yawRad = Math.toRadians(player.getYRot());
        dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(-Math.sin(yawRad), 0.0D, Math.cos(yawRad)) : dir.normalize();
        double travel = range;

        LivingEntity aimed = SpellCombat.aimedEntity(level, player, range + 2.0D, e -> SpellCombat.canHarm(player, e));
        if (aimed != null) {
            Vec3 to = aimed.position().subtract(player.position());
            double flat = Math.hypot(to.x, to.z);
            if (flat > 1.0E-3D) {
                dir = new Vec3(to.x / flat, 0.0D, to.z / flat);
                travel = Math.min(range, Math.max(0.0D, flat - STOP_SHORT));
            }
        }

        Vec3 from = player.position();
        Vec3 first = advance(level, player, from, dir);
        for (double d = STEP; first != null && d <= START_AHEAD; d += STEP) {
            from = first;
            first = advance(level, player, from, dir);
        }
        Vec3 to = from;
        for (double d = from.distanceTo(player.position()); d < travel; d += STEP) {
            Vec3 next = advance(level, player, to, dir);
            if (next == null) {
                break;
            }
            to = next;
        }

        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        PhantomSlashPayload payload = new PhantomSlashPayload(player.getId(), from, to, yaw,
            player.getMainArm() == HumanoidArm.LEFT);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(viewer, payload);
        }
        ServerPlayNetworking.send(player, payload);

        Vec3 start = from;
        Vec3 end = to;
        Vec3 facing = dir;
        SpellKit.sound(level, start, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9F, 1.4F);
        SpellKit.sound(level, start, SoundEvents.BREEZE_INHALE, 0.8F, 1.8F);
        SpellKit.later(PhantomTimeline.FORMED, () -> {
            SpellKit.sound(level, start, SoundEvents.BREEZE_JUMP, 1.0F, 1.5F);
            SpellKit.sound(level, start, SoundEvents.WIND_CHARGE_THROW, 0.9F, 1.3F);
        });
        SpellKit.later(PhantomTimeline.STRIKE, () -> strike(level, player, start, end, facing, spellLevel));
        SpellKit.later(PhantomTimeline.FADE, () -> SpellKit.sound(level, end, SoundEvents.BREEZE_SLIDE, 0.7F, 1.6F));
    }

    private static @Nullable Vec3 advance(final ServerLevel level, final ServerPlayer player, final Vec3 at, final Vec3 dir) {
        Vec3 next = at.add(dir.scale(STEP));
        AABB box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(next);
        if (!level.noCollision(player, box)) {
            for (double up : new double[] {0.5D, 1.0D}) {
                if (level.noCollision(player, box.move(0.0D, up, 0.0D))) {
                    return next.add(0.0D, up, 0.0D);
                }
            }
            return null;
        }
        if (player.onGround()) {
            for (double down : new double[] {0.5D, 1.0D, 1.5D}) {
                if (level.noCollision(player, box.move(0.0D, -down + 0.5D, 0.0D))
                    && !level.noCollision(player, box.move(0.0D, -down, 0.0D))) {
                    return next.add(0.0D, -down + 0.5D, 0.0D);
                }
            }
        }
        return next;
    }

    private static void strike(final ServerLevel level, final ServerPlayer player, final Vec3 from, final Vec3 to,
                               final Vec3 facing, final int spellLevel) {
        if (!player.isAlive() || player.isRemoved() || player.level() != level) {
            return;
        }
        Vec3 chest = to.add(0.0D, 1.1D, 0.0D);
        Set<LivingEntity> hit = new HashSet<>();

        Vec3 path = to.subtract(from);
        int samples = Math.max(1, (int) Math.ceil(path.length() / 0.75D));
        for (int i = 0; i <= samples; i++) {
            Vec3 at = from.add(path.scale(i / (double) samples)).add(0.0D, 0.9D, 0.0D);
            hit.addAll(SpellCombat.harmableNear(level, player, at, PATH_WIDTH));
        }
        for (LivingEntity target : SpellCombat.harmableNear(level, player, chest, REACH)) {
            Vec3 offset = target.getBoundingBox().getCenter().subtract(chest);
            Vec3 flat = new Vec3(offset.x, 0.0D, offset.z);
            boolean inArc = flat.lengthSqr() < 1.0D || flat.normalize().dot(facing) > -0.3D;
            if (inArc && SpellCombat.hasLineOfSight(level, chest, target)) {
                hit.add(target);
            }
        }

        for (LivingEntity target : hit) {
            if (SpellCombat.damage(level, player, target, SpellSchool.WIND, damage(spellLevel), 1)) {
                SpellCombat.shove(target, to.subtract(facing), 0.8D, 0.3D);
                Vec3 c = target.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 10, 0.25D, 0.35D, 0.25D, 0.35D);
                level.sendParticles(ParticleTypes.SMALL_GUST, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }

        SpellKit.sound(level, chest, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.7F);
        SpellKit.sound(level, chest, SoundEvents.BREEZE_SHOOT, 1.0F, 1.4F);
        SpellKit.sound(level, chest, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.9F, 1.5F);
        if (!hit.isEmpty()) {
            SpellKit.sound(level, chest, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.9F);
        }
    }
}
