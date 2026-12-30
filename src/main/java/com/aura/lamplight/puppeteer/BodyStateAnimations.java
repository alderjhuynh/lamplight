package com.aura.lamplight.puppeteer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PlayerRideableJumping;

final class BodyStateAnimations {
    private BodyStateAnimations() {}

    private static final int RESPAWN_DELAY_TICKS = 5;
    private static final double DIVE_SPEED = 0.35;
    private static final int MIN_SWIM_TICKS = 20;

    private static final class Body {
        boolean alive = true;
        boolean sleeping;
        boolean inWater;
        boolean charging;
        Entity vehicle;
        double y;
        double fall;
        int wetTicks;
        int respawnIn;
    }

    private static final Map<UUID, Body> BODIES = new ConcurrentHashMap<>();

    static void forget(final UUID uuid) {
        BODIES.remove(uuid);
    }

    static boolean isChargingMountJump(final ServerPlayer player) {
        return player.getVehicle() instanceof PlayerRideableJumping && player.getLastClientInput().jump();
    }

    static void tick(final ServerPlayer player) {
        if (player.isSpectator()) {
            BODIES.remove(player.getUUID());
            return;
        }
        Body body = BODIES.get(player.getUUID());
        boolean alive = player.isAlive();
        boolean sleeping = player.isSleeping();
        boolean inWater = player.isInWater();
        boolean charging = isChargingMountJump(player);
        Entity vehicle = player.getVehicle();
        if (body == null) {
            body = new Body();
            body.alive = alive;
            body.sleeping = sleeping;
            body.inWater = inWater;
            body.vehicle = vehicle;
            body.y = player.getY();
            BODIES.put(player.getUUID(), body);
            return;
        }

        if (body.alive && !alive) {
            PlayerActionAnimations.cancel(player);
            play(player, "death");
        } else if (!body.alive && alive) {
            PlayerAnimationTracker.release(player, Puppeteer.id("death"));
            body.respawnIn = RESPAWN_DELAY_TICKS;
        }
        if (body.respawnIn > 0 && --body.respawnIn == 0) {
            play(player, "respawn");
        }

        if (alive) {
            if (sleeping != body.sleeping) {
                PlayerActionAnimations.cancel(player);
                play(player, sleeping ? "sleep_enter" : "sleep_wake");
            }
            if (vehicle != body.vehicle) {
                if (vehicle != null) {
                    play(player, "mount");
                } else if (body.alive) {
                    play(player, "dismount");
                }
            }
            if (body.charging && !charging && vehicle != null) {
                play(player, "ride_jump_release");
            }
            if (inWater && !body.inWater && body.fall > DIVE_SPEED && vehicle == null) {
                play(player, "dive_enter");
            } else if (!inWater && body.inWater && body.wetTicks >= MIN_SWIM_TICKS
                    && vehicle == null && !player.isFallFlying()) {
                play(player, "exit_water");
            }
        }

        body.alive = alive;
        body.sleeping = sleeping;
        body.inWater = inWater;
        body.charging = charging;
        body.vehicle = vehicle;
        body.wetTicks = inWater ? body.wetTicks + 1 : 0;
        body.fall = body.y - player.getY();
        body.y = player.getY();
    }

    private static void play(final ServerPlayer player, final String name) {
        PlayerAnimationTracker.playOnce(player, Puppeteer.id(name));
    }
}
