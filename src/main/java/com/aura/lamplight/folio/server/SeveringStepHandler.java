package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.attribute.FolioAttributes;
import com.aura.lamplight.folio.particle.ArcaneSlashParticleOptions;
import com.aura.lamplight.folio.sound.FolioSounds;
import com.aura.lamplight.folio.spell.SeveringStepSpell;
import com.aura.lamplight.folio.spell.SpellAim;
import com.aura.lamplight.folio.spell.SpellTargeting;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class SeveringStepHandler {
    private SeveringStepHandler() {}

    private static final double STEP = 0.2D;
    private static final double SLASH_RADIUS = 3.5D;
    private static final float SPLASH_SHARE = 0.6F;
    private static final float SLASH_SIZE = 3.2F;
    private static final boolean VERTICAL_SLASH = true;

    public static void cast(final ServerLevel level, final ServerPlayer caster, final SeveringStepSpell spell,
                            final int spellLevel) {
        LivingEntity target = SpellTargeting.resolve(level, caster, spell.targeting(spellLevel));
        if (target != null && target.isInvisibleTo(caster)) {
            target = null;
        }
        if (target == null) {
            blink(level, caster, spellLevel);
        } else {
            sever(level, caster, target, spellLevel);
        }
    }

    private static void blink(final ServerLevel level, final ServerPlayer caster, final int spellLevel) {
        Vec3 destination = blinkDestination(level, caster, SeveringStepSpell.blinkRange(spellLevel));
        if (destination == null) {
            SpellKit.fail(caster, "severing_step.no_room");
            return;
        }
        Vec3 from = caster.position();
        move(level, caster, destination, caster.getYRot(), caster.getXRot());
        com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(caster, com.aura.lamplight.puppeteer.Puppeteer.id("blink_arrive"));
        caster.resetFallDistance();
        departArrive(level, caster, from, destination);
    }

    private static @Nullable Vec3 blinkDestination(final ServerLevel level, final ServerPlayer caster, final double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = SpellAim.direction(caster, 1.0F).normalize();
        double eyeHeight = caster.getEyeHeight();
        double[] lifts = {eyeHeight, eyeHeight * 0.5D, 0.0D};

        Vec3 best = null;
        for (double d = STEP; d <= range + 1.0E-6D; d += STEP) {
            Vec3 point = eye.add(look.scale(d));
            BlockPos pos = BlockPos.containing(point);
            if (!level.hasChunkAt(pos)) {
                break;
            }
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty() && shape.bounds().move(pos).contains(point)) {
                break;
            }
            for (double lift : lifts) {
                Vec3 feet = point.subtract(0.0D, lift, 0.0D);
                if (fits(level, caster, feet)) {
                    best = feet;
                    break;
                }
            }
        }
        return best == null || best.distanceToSqr(caster.position()) < 1.0D ? null : best;
    }

    private static boolean fits(final ServerLevel level, final ServerPlayer caster, final Vec3 feet) {
        if (feet.y < level.getMinY()) {
            return false;
        }
        AABB box = caster.getDimensions(caster.getPose()).makeBoundingBox(feet).deflate(1.0E-4D);
        return level.getWorldBorder().isWithinBounds(box) && level.noBlockCollision(caster, box);
    }

    private static void sever(final ServerLevel level, final ServerPlayer caster, final LivingEntity target,
                              final int spellLevel) {
        Vec3 arrival = arrivalBeside(level, caster, target);
        if (arrival == null) {
            SpellKit.fail(caster, "severing_step.no_room");
            return;
        }
        Vec3 from = caster.position();
        Vec3 cameraLook = SpellAim.ray(caster, 1.0F).direction();
        Vec3 center = target.getBoundingBox().getCenter();
        Vec3 toward = center.subtract(arrival.add(0.0D, caster.getEyeHeight(), 0.0D));
        float yaw = Mth.wrapDegrees((float) (Mth.atan2(toward.z, toward.x) * Mth.RAD_TO_DEG) - 90.0F);
        float pitch = (float) -(Mth.atan2(toward.y, toward.horizontalDistance()) * Mth.RAD_TO_DEG);

        move(level, caster, arrival, yaw, pitch);
        departArrive(level, caster, from, arrival);

        Vec3 direction = new Vec3(cameraLook.x, 0.0D, cameraLook.z);
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = new Vec3(toward.x, 0.0D, toward.z);
        }
        direction = direction.lengthSqr() < 1.0E-6D ? caster.getViewVector(1.0F) : direction.normalize();
        slashVisuals(level, target, direction);

        boolean hit = slash(level, caster, target, spellLevel);
        caster.resetFallDistance();

        SpellKit.sound(level, center,
            hit ? FolioSounds.SEVERING_STEP_HIT : FolioSounds.SEVERING_STEP_MISS, 1.3F, 1.0F);
    }

    private static @Nullable Vec3 arrivalBeside(final ServerLevel level, final ServerPlayer caster,
                                                final LivingEntity target) {
        Vec3 base = target.position();
        Vec3 back = new Vec3(caster.getX() - base.x, 0.0D, caster.getZ() - base.z);
        if (back.lengthSqr() < 1.0E-6D) {
            Vec3 view = caster.getViewVector(1.0F);
            back = new Vec3(-view.x, 0.0D, -view.z);
        }
        back = back.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : back.normalize();
        double standoff = target.getBbWidth() * 0.5D + 1.6D;

        int[] angles = {0, 45, -45, 90, -90, 135, -135, 180};
        double[] heights = {0.0D, 1.0D, -1.0D};
        for (int angle : angles) {
            Vec3 side = back.yRot(angle * Mth.DEG_TO_RAD);
            for (double height : heights) {
                Vec3 feet = base.add(side.x * standoff, height, side.z * standoff);
                if (fits(level, caster, feet) && sees(level, caster, feet, target)) {
                    return feet;
                }
            }
        }
        Vec3 above = base.add(0.0D, target.getBbHeight() + 0.2D, 0.0D);
        return fits(level, caster, above) && sees(level, caster, above, target) ? above : null;
    }

    private static boolean sees(final ServerLevel level, final ServerPlayer caster, final Vec3 feet,
                                final LivingEntity target) {
        return level.clip(new ClipContext(feet.add(0.0D, caster.getEyeHeight(), 0.0D),
            target.getBoundingBox().getCenter(),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getType() == HitResult.Type.MISS;
    }

    private static boolean slash(final ServerLevel level, final ServerPlayer caster, final LivingEntity target,
                                 final int spellLevel) {
        ItemStack weapon = caster.getWeaponItem();
        Vec3 center = target.getBoundingBox().getCenter();
        List<LivingEntity> nearby = SpellCombat.harmableNear(level, caster, center, SLASH_RADIUS);

        LivingEntity struck = null;
        if (strike(level, caster, weapon, target, spellLevel, true)) {
            struck = target;
        }
        for (LivingEntity other : nearby) {
            if (other == target || BloodveilState.isVeiled(other)
                || !SpellCombat.hasLineOfSight(level, center, other)) {
                continue;
            }
            if (strike(level, caster, weapon, other, spellLevel, false) && struck == null) {
                struck = other;
            }
        }
        if (struck == null) {
            return false;
        }

        if (!weapon.isEmpty() && weapon.hurtEnemy(struck, caster)) {
            weapon.postHurtEnemy(struck, caster);
            if (weapon.isEmpty()) {
                caster.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        }
        caster.setLastHurtMob(struck);
        return true;
    }

    private static boolean strike(final ServerLevel level, final ServerPlayer caster, final ItemStack weapon,
                                  final LivingEntity victim, final int spellLevel, final boolean primary) {
        DamageSource source = weapon.getDamageSource(caster);
        float base = (float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float enchanted = EnchantmentHelper.modifyDamage(level, weapon, victim, source, base);

        AttributeInstance power = caster.getAttribute(
            BuiltInRegistries.ATTRIBUTE.wrapAsHolder(FolioAttributes.SPELL_DAMAGE));
        float spellPower = (power == null ? 1.0F : (float) power.getValue())
            * SpellbookBonuses.schoolPower(caster, com.aura.lamplight.folio.spell.SpellSchool.ARCANE);

        float damage = enchanted * SeveringStepSpell.weaponScale(spellLevel)
            + SeveringStepSpell.arcaneBonus(spellLevel) * spellPower;
        if (primary) {
            damage += weapon.getItem().getAttackDamageBonus(victim, base, source);
        } else {
            damage *= SPLASH_SHARE;
        }

        float health = victim.getHealth();
        Vec3 movement = victim.getDeltaMovement();
        victim.invulnerableTime = 0;
        boolean[] hurt = new boolean[1];
        final float dealt = damage;
        com.aura.lamplight.folio.warlock.Devotion.asSpell(com.aura.lamplight.folio.spell.SpellSchool.ARCANE,
            () -> hurt[0] = victim.hurtServer(level, source, dealt));
        if (!hurt[0]) {
            return false;
        }
        if (primary) {
            float knockback = EnchantmentHelper.modifyKnockback(level, weapon, victim, source,
                (float) caster.getAttributeValue(Attributes.ATTACK_KNOCKBACK)) / 2.0F + 0.5F;
            caster.causeExtraKnockback(victim, knockback, movement, source, damage, true);
        }
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, victim, source, weapon);
        caster.awardStat(Stats.DAMAGE_DEALT, Math.round((health - victim.getHealth()) * 10.0F));
        return true;
    }

    private static void move(final ServerLevel level, final ServerPlayer caster, final Vec3 to,
                             final float yaw, final float pitch) {
        caster.stopRiding();
        caster.teleportTo(level, to.x, to.y, to.z, Set.of(), yaw, pitch, false);
    }

    private static void slashVisuals(final ServerLevel level, final LivingEntity target, final Vec3 direction) {
        double x = target.getX();
        double y = target.getY(0.5D);
        double z = target.getZ();
        level.sendParticles(new ArcaneSlashParticleOptions(direction, SLASH_SIZE * 1.25F, true, VERTICAL_SLASH),
            true, true, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.WITCH, x, y, z, 30, 0.8D, 0.6D, 0.8D, 0.1D);
    }

    private static void departArrive(final ServerLevel level, final ServerPlayer caster,
                                     final Vec3 from, final Vec3 to) {
        double mid = caster.getBbHeight() * 0.5D;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + mid, from.z, 24, 0.3D, 0.6D, 0.3D, 0.05D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + mid, to.z, 24, 0.3D, 0.6D, 0.3D, 0.05D);
        SpellKit.sound(level, to, FolioSounds.SEVERING_STEP_CAST, 1.0F, 1.0F);
    }
}
