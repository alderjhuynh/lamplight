package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.CrimsonStepPayload;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CrimsonStepSpell extends Spell {
    private static final double TARGET_RANGE = 32.0D;
    private static final double NO_TARGET_RANGE = 4.0D;
    private static final int MANA = 8;
    private static final int MANA_TARGETED = 35;
    private static final int COOLDOWN = 20 * 10;
    private static final int COOLDOWN_NO_TARGET = 20 * 2;
    private static final float SIDE_ANGLE = 18.0F;
    private static final int DEPART_TICKS = 3;
    private static final int GRACE_TICKS = 8;
    private static final double STEP = 0.25D;

    private static final Map<UUID, Long> PROTECTED = new HashMap<>();

    CrimsonStepSpell() {
        super(Folio.id("crimson_step"), Component.translatable("spell.lamplight.crimson_step"),
            SpellSchool.BLOOD, MANA, 0, COOLDOWN, true);
    }

    @Override public CastPose pose() { return CastPose.CLENCH; }
    @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(TARGET_RANGE); }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity target = SpellTargeting.resolve(level, player, targeting(1));
        if (target != null && target.isInvisibleTo(player)) {
            target = null;
        }

        Input input = player.getLastClientInput();
        boolean left = input.left() && !input.right();

        Vec3 destination = target == null ? along(level, player, left) : beside(level, player, target);
        if (destination == null) {
            SpellKit.fail(player, "crimson_step.no_room");
            return;
        }
        if (target != null && !FolioManaHandler.spend(player, MANA_TARGETED - MANA)) {
            SpellKit.fail(player, "crimson_step.no_mana");
            return;
        }
        if (target == null) {
            FolioCastHandler.overrideCooldown(player, COOLDOWN_NO_TARGET);
        }

        Vec3 from = player.position();
        int faceId = target == null ? -1 : target.getId();
        PROTECTED.put(player.getUUID(), level.getGameTime() + DEPART_TICKS + GRACE_TICKS);

        SpellKit.sound(level, from, SoundEvents.SCULK_CLICKING, 1.0F, 0.6F);
        BloodveilSpell.ownSound(player, net.minecraft.core.Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 0.7F, 1.0F);
        BloodveilSpell.ownSound(player, SoundEvents.AMBIENT_CAVE, 0.6F, 0.5F);
        PlayerAnimationTracker.playOnce(player, Puppeteer.id(
            target != null ? "crimson_step" : left ? "crimson_step_left" : "crimson_step_right"));
        send(player, new CrimsonStepPayload(player.getId(), from, destination, faceId, false));

        final LivingEntity locked = target;
        SpellKit.later(DEPART_TICKS, () -> arrive(level, player, locked, from, destination));
    }

    private static void arrive(final ServerLevel level, final ServerPlayer player, final @Nullable LivingEntity target,
                               final Vec3 from, final Vec3 planned) {
        if (!player.isAlive() || player.isRemoved() || player.level() != level) {
            PROTECTED.remove(player.getUUID());
            return;
        }
        Vec3 to = planned;
        if (target != null && target.isAlive() && target.level() == level
            && target.distanceToSqr(from) <= (TARGET_RANGE + 4.0D) * (TARGET_RANGE + 4.0D)) {
            Vec3 fresh = beside(level, player, target);
            if (fresh != null) {
                to = fresh;
            }
        }
        if (!fits(level, player, to)) {
            to = player.position();
        }

        player.stopRiding();
        player.teleportTo(level, to.x, to.y, to.z, Set.of(Relative.Y_ROT, Relative.X_ROT), 0.0F, 0.0F, false);
        player.resetFallDistance();

        SpellKit.sound(level, to, SoundEvents.SCULK_CLICKING_STOP, 1.0F, 0.7F);
        int faceId = target != null && target.isAlive() ? target.getId() : -1;
        send(player, new CrimsonStepPayload(player.getId(), from, to, faceId, true));
    }

    private static @Nullable Vec3 along(final ServerLevel level, final ServerPlayer player, final boolean left) {
        Vec3 look = SpellAim.ray(player, 1.0F).direction().normalize();
        Vec3 dir = look.yRot((left ? SIDE_ANGLE : -SIDE_ANGLE) * Mth.DEG_TO_RAD);
        Vec3 step = dir.scale(STEP);
        Vec3 flat = new Vec3(step.x, 0.0D, step.z);

        Vec3 at = player.position();
        for (double travelled = STEP; travelled <= NO_TARGET_RANGE + 1.0E-6D; travelled += STEP) {
            Vec3 next = at.add(step);
            if (!fits(level, player, next)) {
                next = stepUp(level, player, at, next);
                if (next == null && flat.lengthSqr() > 1.0E-4D) {
                    Vec3 slide = at.add(flat);
                    next = fits(level, player, slide) ? slide : stepUp(level, player, at, slide);
                }
                if (next == null) {
                    break;
                }
            }
            at = next;
        }
        return at.distanceToSqr(player.position()) < 1.0D ? null : at;
    }

    private static @Nullable Vec3 stepUp(final ServerLevel level, final ServerPlayer player,
                                         final Vec3 at, final Vec3 next) {
        for (double lift = 0.25D; lift <= 1.0D; lift += 0.25D) {
            Vec3 raised = next.add(0.0D, lift, 0.0D);
            if (fits(level, player, at.add(0.0D, lift, 0.0D)) && fits(level, player, raised)) {
                return raised;
            }
        }
        return null;
    }

    private static @Nullable Vec3 beside(final ServerLevel level, final ServerPlayer player, final LivingEntity target) {
        return beside(level, player, target, target.getBbWidth() * 0.5D + 1.4D);
    }

    static @Nullable Vec3 beside(final ServerLevel level, final ServerPlayer player, final LivingEntity target,
                                 final double standoff) {
        Vec3 base = target.position();
        Vec3 back = new Vec3(player.getX() - base.x, 0.0D, player.getZ() - base.z);
        if (back.lengthSqr() < 1.0E-6D) {
            Vec3 view = player.getViewVector(1.0F);
            back = new Vec3(-view.x, 0.0D, -view.z);
        }
        back = back.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : back.normalize();

        for (int angle : new int[] {0, 45, -45, 90, -90, 135, -135, 180}) {
            Vec3 side = back.yRot(angle * Mth.DEG_TO_RAD);
            for (double height : new double[] {0.0D, 1.0D, -1.0D}) {
                Vec3 feet = base.add(side.x * standoff, height, side.z * standoff);
                if (fits(level, player, feet) && level.clip(new ClipContext(
                        feet.add(0.0D, player.getEyeHeight(), 0.0D), target.getBoundingBox().getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                    return feet;
                }
            }
        }
        return null;
    }

    static boolean fits(final ServerLevel level, final ServerPlayer player, final Vec3 feet) {
        if (feet.y < level.getMinY() || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(feet))) {
            return false;
        }
        AABB box = player.getDimensions(player.getPose()).makeBoundingBox(feet).deflate(1.0E-4D);
        return level.getWorldBorder().isWithinBounds(box) && level.noBlockCollision(player, box);
    }

    private static void send(final ServerPlayer player, final CrimsonStepPayload payload) {
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    static void registerHooks() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Long until = PROTECTED.get(entity.getUUID());
            if (until == null) {
                return true;
            }
            if (entity.level().getGameTime() >= until) {
                PROTECTED.remove(entity.getUUID());
                return true;
            }
            return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            PROTECTED.remove(handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PROTECTED.clear());
    }
}
