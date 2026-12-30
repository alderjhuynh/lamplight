package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.GalefistPayload;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.sound.FolioSounds;
import com.aura.lamplight.folio.spell.AimRay;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellAim;
import com.aura.lamplight.folio.spell.SpellSchool;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class GalefistHandler {
    private GalefistHandler() {}

    private static final int STRIKE_DELAY = 2;
    private static final double REACH = 3.5D;
    private static final double HIT_MARGIN = 0.45D;

    private static final double[] DAMAGE = {6.0D, 7.5D, 9.0D, 11.0D, 13.0D};
    private static final double[] KNOCKBACK = {1.0D, 1.2D, 1.4D, 1.65D, 1.9D};
    private static final double[] LAUNCH = {0.9D, 1.05D, 1.2D, 1.35D, 1.5D};

    private static final Map<UUID, Integer> LAUNCHED = new HashMap<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(GalefistHandler::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> LAUNCHED.clear());
        DamageEffectHooks.registerModifier((level, target, source, damage) ->
            source.is(DamageTypeTags.IS_FALL) && LAUNCHED.containsKey(target.getUUID()) ? 0.0F : damage);
    }

    public static void broadcast(final Player caster, final GalefistPayload payload) {
        for (ServerPlayer viewer : PlayerLookup.tracking(caster)) {
            if (viewer != caster) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
        if (caster instanceof ServerPlayer self) {
            ServerPlayNetworking.send(self, payload);
        }
    }

    public static GalefistPayload signal(final Player caster, final int stage, final float power) {
        return new GalefistPayload(caster.getId(), stage, power, caster.position(), caster.getLookAngle(), 0);
    }

    public static void fire(final ServerLevel level, final Player caster, final int spellLevel, final float power) {
        AimRay ray = SpellAim.ray(caster, 1.0F);
        Vec3 origin = ray.origin();
        Vec3 dir = ray.direction().normalize();
        broadcast(caster, new GalefistPayload(caster.getId(), GalefistPayload.PUNCH, power, origin, dir, 0));
        SpellKit.later(STRIKE_DELAY, () -> {
            if (caster.isAlive() && !caster.isRemoved() && caster.level() == level) {
                strike(level, caster, origin, dir, spellLevel, power);
                if (caster instanceof ServerPlayer player) {
                    com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id("galefist_recoil"));
                }
            }
        });
    }

    private static void strike(
        final ServerLevel level, final Player caster, final Vec3 origin, final Vec3 dir,
        final int spellLevel, final float power
    ) {
        Vec3 end = origin.add(dir.scale(REACH));
        BlockHitResult block = level.clip(new ClipContext(
            origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        boolean hitBlock = block.getType() != HitResult.Type.MISS;
        if (hitBlock) {
            end = block.getLocation();
        }

        LivingEntity target = firstTarget(level, caster, origin, end);
        if (target != null) {
            punch(level, caster, target, dir, spellLevel, power);
        } else if (hitBlock) {
            Vec3 at = block.getLocation();
            Vec3 normal = block.getDirection().getUnitVec3();
            broadcast(caster, new GalefistPayload(caster.getId(), GalefistPayload.HIT_BLOCK, power, at, normal,
                Block.getId(level.getBlockState(block.getBlockPos()))));
            impactSounds(level, at, power);
            launch(caster, dir, spellLevel, power);
        } else {
            Vec3 at = origin.add(dir.scale(2.0D));
            broadcast(caster, new GalefistPayload(caster.getId(), GalefistPayload.WHIFF, power, at, dir, 0));
        }
    }

    private static @Nullable LivingEntity firstTarget(
        final ServerLevel level, final Player caster, final Vec3 origin, final Vec3 end
    ) {
        AABB search = new AABB(origin, end).inflate(1.0D);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, search,
                candidate -> SpellCombat.canHarm(caster, candidate))) {
            AABB box = entity.getBoundingBox().inflate(HIT_MARGIN);
            Vec3 touch = box.contains(origin) ? origin : box.clip(origin, end).orElse(null);
            if (touch == null || !SpellCombat.hasLineOfSight(level, origin, entity)) {
                continue;
            }
            double distance = entity.getBoundingBox().getCenter().distanceToSqr(origin);
            if (distance < bestDistance) {
                best = entity;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static void punch(
        final ServerLevel level, final Player caster, final LivingEntity target, final Vec3 dir,
        final int spellLevel, final float power
    ) {
        Vec3 at = target.getBoundingBox().getCenter().subtract(dir.scale(target.getBbWidth() * 0.5D));
        broadcast(caster, new GalefistPayload(caster.getId(), GalefistPayload.HIT_ENTITY, power, at, dir, 0));
        impactSounds(level, at, power);

        float damage = (float) (Spell.tierD(spellLevel, DAMAGE) * (0.4D + 0.6D * power));
        if (!SpellCombat.damageNoKnockback(level, caster, target, SpellSchool.WIND, damage, 1)) {
            return;
        }
        double give = Math.max(0.0D, 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        double strength = Spell.tierD(spellLevel, KNOCKBACK) * (0.5D + 0.5D * power) * give;
        Vec3 push = dir.scale(strength).add(0.0D, 0.35D * (0.5D + 0.5D * power) * give, 0.0D);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.3D).add(push));
        target.hurtMarked = true;
    }

    private static void launch(final Player caster, final Vec3 dir, final int spellLevel, final float power) {
        if (!(caster instanceof ServerPlayer player) || player.isPassenger()) {
            return;
        }
        double speed = Spell.tierD(spellLevel, LAUNCH) * (0.45D + 0.55D * power);
        Vec3 push = dir.scale(-speed);
        Vec3 known = player.getKnownMovement();
        double y = push.y;
        if (dir.y < 0.3D) {
            y = Math.max(y, 0.25D + 0.2D * power);
        }
        player.setDeltaMovement(known.x * 0.4D + push.x, y, known.z * 0.4D + push.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        LAUNCHED.put(player.getUUID(), 0);
    }

    private static void impactSounds(final ServerLevel level, final Vec3 at, final float power) {
        SpellKit.sound(level, at, FolioSounds.GALEFIST_IMPACT, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        SpellKit.sound(level, at, SoundEvents.WIND_CHARGE_BURST.value(), 0.5F + 0.6F * power, 1.1F - 0.3F * power);
    }

    private static void tick(final MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> iterator = LAUNCHED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            int age = entry.getValue() + 1;
            entry.setValue(age);
            if (player == null || !player.isAlive() || age > 200
                || age > 5 && (player.onGround() || player.isInWater() || player.isFallFlying())) {
                iterator.remove();
            }
        }
    }
}
