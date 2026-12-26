package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.ClawSlashPayload;
import com.aura.lamplight.folio.FeralClaws;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.fx.ClawArc;
import com.aura.lamplight.folio.fx.EntityFx;
import com.aura.lamplight.folio.spell.FeralClawsSpell;
import com.aura.lamplight.folio.spell.NatureSpells;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FeralClawsHandler {
    private FeralClawsHandler() {}

    private static final int MIN_SWING_GAP = 6;
    private static final int COMBO_RESET = 30;
    private static final float CHARGED = 0.8F;
    private static final double CLEAVE_RADIUS = 3.5D;
    private static final float CLEAVE_SHARE = 0.5F;

    private static final Identifier STANCE = Puppeteer.id("feral_claws_stance");
    private static final Identifier SWIPE_RIGHT = Puppeteer.id("feral_claw_swipe_right");
    private static final Identifier SWIPE_LEFT = Puppeteer.id("feral_claw_swipe_left");
    private static final Identifier CROSS = Puppeteer.id("feral_claw_cross");

    private static final class State {
        int combo;
        long lastSwing = -1000L;

        int stepAt(final long now) {
            return now - lastSwing > COMBO_RESET ? 0 : combo;
        }
    }

    public static void activate(final ServerLevel level, final ServerPlayer player, final Spell spell, final int spellLevel) {
        TimedBuffs.Buff buff = TimedBuffs.start(player, spell, spellLevel, FeralClawsSpell.durationTicks(spellLevel), true,
            new TimedBuffs.Listener() {
                @Override
                public void onTick(final ServerPlayer p, final TimedBuffs.Buff b) {
                    long now = p.level().getGameTime();
                    if ((now - b.startTick) % 20 == 0) {
                        sync(p, b, b.remainingTicks(now));
                    }
                }

                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff b, final boolean expired) {
                    end(p);
                }
            });
        buff.state = new State();
        sync(player, buff, buff.durationTicks);
        PlayerAnimationTracker.hold(player, STANCE);

        Vec3 chest = player.position().add(0.0D, 1.0D, 0.0D);
        level.sendParticles(leaves(), chest.x, chest.y, chest.z, 30, 0.45D, 0.45D, 0.45D, 0.05D);
        level.sendParticles(ParticleTypes.COMPOSTER, chest.x, chest.y, chest.z, 16, 0.5D, 0.5D, 0.5D, 0.0D);
        SpellKit.sound(level, player, SoundEvents.SWEET_BERRY_BUSH_PLACE, 1.4F, 0.6F);
        SpellKit.sound(level, player, SoundEvents.ROOTED_DIRT_BREAK, 1.2F, 0.7F);
        SpellKit.sound(level, player, SoundEvents.MANGROVE_ROOTS_BREAK, 1.0F, 0.8F);
    }

    private static void sync(final ServerPlayer player, final TimedBuffs.Buff buff, final int ticks) {
        EntityFx.set(player, EntityFx.Kind.CLAWS, FeralClawsSpell.ID, 0xFF000000 | buff.level, ticks);
    }

    private static void end(final ServerPlayer player) {
        EntityFx.clear(player, EntityFx.Kind.CLAWS, FeralClawsSpell.ID);
        PlayerAnimationTracker.release(player, STANCE);
        if (player.isAlive() && player.level() instanceof ServerLevel level) {
            level.sendParticles(leaves(), player.getX(), player.getY() + 0.9D, player.getZ(), 20, 0.35D, 0.3D, 0.35D, 0.02D);
            SpellKit.sound(level, player, SoundEvents.SWEET_BERRY_BUSH_BREAK, 1.0F, 0.5F);
            SpellKit.sound(level, player, SoundEvents.AZALEA_LEAVES_BREAK, 1.0F, 0.7F);
        }
    }

    /**
     * Turns an attack input into a claw swipe.
     *
     * @param held the button is being held rather than freshly pressed, which only matters while mining
     * @return false if the player has no claws out, so the usual attack animation should play
     */
    public static boolean swing(final ServerPlayer player, final boolean held) {
        TimedBuffs.Buff buff = TimedBuffs.get(player, NatureSpells.FERAL_CLAWS);
        if (buff == null || !(buff.state instanceof State state)) {
            return false;
        }
        if (player.isSpectator() || Frozen.is(player) || !(player.level() instanceof ServerLevel level)) {
            return true;
        }
        if (held && player.pick(player.blockInteractionRange(), 1.0F, false).getType() != HitResult.Type.BLOCK) {
            return true;
        }
        long now = level.getGameTime();
        if (now - state.lastSwing < MIN_SWING_GAP) {
            return true;
        }
        int step = state.stepAt(now);
        state.combo = (step + 1) % 3;
        state.lastSwing = now;

        boolean finisher = step == ClawArc.FINISHER;
        boolean mirrored = player.getMainArm() == HumanoidArm.LEFT;
        Identifier animation = finisher ? CROSS : (step == 0) != mirrored ? SWIPE_RIGHT : SWIPE_LEFT;
        for (Identifier other : new Identifier[] {SWIPE_RIGHT, SWIPE_LEFT, CROSS}) {
            PlayerAnimationTracker.release(player, other);
        }
        PlayerAnimationTracker.playOnce(player, animation);

        // Mining gets the arm motion only; the slash effects are for attacks.
        if (!held) {
            slash(level, player, step, mirrored);
        }
        return true;
    }

    private static void slash(final ServerLevel level, final ServerPlayer player, final int step, final boolean mirrored) {
        boolean finisher = step == ClawArc.FINISHER;
        ClawSlashPayload payload = new ClawSlashPayload(player.getId(), player.getYRot(), player.getXRot(), step, mirrored);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(viewer, payload);
        }
        ServerPlayNetworking.send(player, payload);

        Vec3 origin = player.getEyePosition().add(0.0D, -0.35D, 0.0D);
        int side = (step == 1) != mirrored ? -1 : 1;
        for (int i = 1; i <= 7; i++) {
            Vec3 at = ClawArc.point(origin, player.getYRot(), player.getXRot(), finisher, side, i % ClawArc.CLAWS, i / 8.0D);
            level.sendParticles(leaves(), at.x, at.y, at.z, 2, 0.08D, 0.08D, 0.08D, 0.02D);
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.COMPOSTER, at.x, at.y, at.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
            }
        }
        if (finisher) {
            Vec3 center = origin.add(player.getLookAngle().scale(2.0D));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 2, 0.5D, 0.2D, 0.5D, 0.0D);
            SpellKit.sound(level, player, SoundEvents.VINE_BREAK, 1.2F, 0.6F);
        }
        SpellKit.sound(level, player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, finisher ? 1.05F : step == 0 ? 1.35F : 1.5F);
        SpellKit.sound(level, player, SoundEvents.SWEET_BERRY_BUSH_BREAK, 0.6F, finisher ? 0.9F : 1.3F);
    }

    /** A claw hit that vanilla has already accepted and damaged. */
    public static void onHit(final ServerPlayer player, final Entity target, final float charge) {
        TimedBuffs.Buff buff = TimedBuffs.get(player, NatureSpells.FERAL_CLAWS);
        if (buff == null || !(buff.state instanceof State state) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(leaves(), target.getX(), target.getY(0.6D), target.getZ(), 12, 0.2D, 0.3D, 0.2D, 0.08D);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6D), target.getZ(), 8, 0.2D, 0.3D, 0.2D, 0.25D);
        SpellKit.sound(level, target, SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, 0.9F, 0.9F);
        if (charge < CHARGED) {
            return;
        }
        SchoolEffects.grant(SchoolStatus.RESILIENCE, player, player, 1);

        // The attack arrives before the swipe it belongs to, so this is the step about to play.
        if (state.stepAt(level.getGameTime()) != ClawArc.FINISHER) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        float damage = (float) FeralClaws.attackDamage(player) * CLEAVE_SHARE;
        for (LivingEntity other : SpellCombat.harmableNear(level, player, player.position(), CLEAVE_RADIUS)) {
            Vec3 to = other.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D);
            if (other == target || to.lengthSqr() < 1.0E-4D || to.normalize().dot(look) < 0.3D || !player.hasLineOfSight(other)) {
                continue;
            }
            if (other.hurtServer(level, player.damageSources().playerAttack(player), damage)) {
                level.sendParticles(leaves(), other.getX(), other.getY(0.6D), other.getZ(), 6, 0.2D, 0.3D, 0.2D, 0.05D);
            }
        }
    }

    private static ParticleOptions leaves() {
        return new BlockParticleOption(ParticleTypes.BLOCK,
            Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 1));
    }
}
