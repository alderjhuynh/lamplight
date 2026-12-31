package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.BloodArtPayload;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class CrimsonRiposteSpell extends ChanneledSpell {
    private static final float DAMAGE = 28.0F; 
    private static final float SPLASH = 14.0F; 
    private static final double SWEEP_RADIUS = 4.5D;
    private static final double REACH = 100.0D; 
    private static final double MELEE_DISTANCE = 5.5D;
    private static final boolean RETURN_AFTER = true;
    private static final int DASH_AT = 3;
    private static final int SWEEP_AT = 8;
    private static final int RETURN_AT = 18;
    private static final int GHOST_LIFE = 16; 

    private static final Set<UUID> GUARDING = new HashSet<>();
    private static final Set<UUID> COUNTERING = new HashSet<>();

    CrimsonRiposteSpell() {
        super(Folio.id("crimson_riposte"), Component.translatable("spell.lamplight.crimson_riposte"),
            SpellSchool.BLOOD, 14, 0.4D, 20 * 16, true);
    }

    @Override public CastPose pose() { return CastPose.CLENCH; }
    @Override public int maxChannelTicks(final int level) { return 20 * 3; }

    @Override
    protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source,
                                final CastOrigin origin, final int spellLevel) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        GUARDING.add(player.getUUID());
        SpellKit.sound(level, player.position(), SoundEvents.SCULK_CLICKING, 1.0F, 0.6F);
        BloodveilSpell.ownSound(player, net.minecraft.core.Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 0.9F, 1.0F);
    }

    @Override
    protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source,
                                  final CastOrigin origin, final int spellLevel, final int heldTicks, final int remaining) {
        if (heldTicks > 0 && heldTicks % 20 == 0 && caster instanceof ServerPlayer player) {
            BloodveilSpell.ownSound(player, net.minecraft.core.Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 0.7F, 1.2F);
        }
        return GUARDING.contains(caster.getUUID());
    }

    @Override
    protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
        GUARDING.remove(caster.getUUID());
    }

    private static boolean isRanged(final ServerPlayer victim, final DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || !SpellCombat.canHarm(victim, attacker)) {
            return false;
        }
        if (source.is(FolioDamageTypes.BLEED) || source.is(FolioDamageTypes.BURN) || source.is(FolioDamageTypes.SHOCK_CHAIN)
            || source.is(FolioDamageTypes.TETHER) || source.is(FolioDamageTypes.VOODOO) || source.is(DamageTypes.THORNS)) {
            return false;
        }
        var direct = source.getDirectEntity();
        return direct instanceof Projectile || (direct != null && direct != attacker)
            || attacker.distanceTo(victim) > MELEE_DISTANCE;
    }

    private static void counter(final ServerPlayer player, final LivingEntity attacker) {
        UUID id = player.getUUID();
        ServerLevel level = player.level();
        COUNTERING.add(id);
        FolioCastHandler.cancelHold(player, false);
        GUARDING.remove(id);

        Vec3 origin = player.position();
        SpellKit.sound(level, origin, SoundEvents.SCULK_CLICKING_STOP, 1.2F, 0.7F);
        PlayerAnimationTracker.playOnce(player, Puppeteer.id("riposte_windup"));

        SpellKit.later(DASH_AT, () -> {
            if (!stillValid(player, level, attacker) || attacker.distanceToSqr(player) > REACH * REACH) {
                COUNTERING.remove(id);
                SpellKit.fail(player, "crimson_riposte.out_of_reach");
                return;
            }
            Vec3 spot = CrimsonStepSpell.beside(level, player, attacker, attacker.getBbWidth() * 0.5D + 2.4D);
            if (spot != null) {
                dash(level, player, spot, attacker.getId());
                BloodArts.send(player, BloodArtPayload.GHOST, origin, Vec3.ZERO, GHOST_LIFE);
            }
            SpellKit.later(SWEEP_AT - DASH_AT, () -> {
                if (stillValid(player, level, attacker)) {
                    sweep(level, player, attacker);
                }
            });
            SpellKit.later(RETURN_AT - DASH_AT, () -> {
                COUNTERING.remove(id);
                if (RETURN_AFTER && spot != null && player.isAlive() && !player.isRemoved() && player.level() == level
                    && CrimsonStepSpell.fits(level, player, origin)) {
                    dash(level, player, origin, attacker.isAlive() ? attacker.getId() : -1);
                }
            });
        });
    }

    private static boolean stillValid(final ServerPlayer player, final ServerLevel level, final LivingEntity target) {
        boolean ok = player.isAlive() && !player.isRemoved() && player.level() == level
            && target.isAlive() && target.level() == level;
        if (!ok) {
            COUNTERING.remove(player.getUUID());
        }
        return ok;
    }

    private static void dash(final ServerLevel level, final ServerPlayer player, final Vec3 to, final int faceId) {
        Vec3 from = player.position();
        player.stopRiding();
        player.teleportTo(level, to.x, to.y, to.z, Set.of(Relative.Y_ROT, Relative.X_ROT), 0.0F, 0.0F, false);
        player.resetFallDistance();
        BloodArts.send(player, BloodArtPayload.DASH, from, to, faceId);
        SpellKit.sound(level, to, SoundEvents.SCULK_CLICKING, 1.0F, 0.8F);
    }

    private static void sweep(final ServerLevel level, final ServerPlayer player, final LivingEntity primary) {
        Vec3 centre = player.position().add(0.0D, 0.9D, 0.0D);
        Vec3 toward = primary.position().subtract(player.position());
        Vec3 forward = new Vec3(toward.x, 0.0D, toward.z);
        forward = forward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();

        BloodArts.send(player, BloodArtPayload.SWEEP, centre, forward, 0);
        BloodArts.send(player, BloodArtPayload.GHOST, player.position(), Vec3.ZERO, GHOST_LIFE);
        PlayerAnimationTracker.playOnce(player, Puppeteer.id("riposte_slash"));
        SpellKit.sound(level, centre, SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.5F);
        SpellKit.sound(level, centre, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F);

        if (primary.distanceTo(player) <= REACH) {
            strike(level, player, primary, DAMAGE);
        }
        for (LivingEntity other : SpellCombat.harmableNear(level, player, centre, SWEEP_RADIUS)) {
            Vec3 offset = other.getBoundingBox().getCenter().subtract(centre);
            if (other != primary && offset.dot(forward) > -0.5D
                && SpellCombat.hasLineOfSight(level, centre, other)) {
                strike(level, player, other, SPLASH);
            }
        }

        Fx fx = Fx.on(level);
        for (int i = 0; i < 28; i++) {
            Vec3 way = Fx.randomDirection(level.getRandom());
            fx.sprite(i % 2 == 0 ? FxSprite.FEATHER : FxSprite.DROP, centre.add(forward.scale(2.0D)).add(way),
                i % 3 == 0 ? Fx.Palette.BLOOD.deep() : Fx.Palette.BLOOD.primary(), 0.3F, 24,
                way.scale(0.18D), 0.1F);
        }
    }

    private static void strike(final ServerLevel level, final ServerPlayer player, final LivingEntity victim,
                               final float amount) {
        victim.invulnerableTime = 0;
        SpellCombat.damage(level, player, victim, SpellSchool.BLOOD, amount, 2);
    }

    static void registerHooks() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && GUARDING.contains(player.getUUID())
                && source.getEntity() instanceof LivingEntity attacker && isRanged(player, source)) {
                counter(player, attacker);
                return false;
            }
            return true;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            GUARDING.remove(handler.getPlayer().getUUID());
            COUNTERING.remove(handler.getPlayer().getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            GUARDING.clear();
            COUNTERING.clear();
        });
    }
}
