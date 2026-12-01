package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class Slide {
    private static final int LANDING_GRACE_TICKS = 6;
    private static final int MAX_SLIDE_TICKS = 40;
    private static final double MIN_START_SPEED = 0.14D;
    private static final double MAX_START_SPEED = 0.55D;
    private static final double FRICTION = 0.955D;
    private static final double END_SPEED = 0.07D;

    private static boolean wasOnGround = true;
    private static boolean wasSneaking = false;
    private static boolean sprintJumped = false;
    private static boolean pending = false;
    private static int graceTicks = 0;
    private static double airSpeed = 0.0D;
    private static Vec3 airDir = Vec3.ZERO;

    private static boolean sliding = false;
    private static int slideTicks = 0;
    private static double speed = 0.0D;
    private static Vec3 dir = Vec3.ZERO;

    public static boolean isSliding() { return sliding; }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || ArcanumEnchantmentHelper.armorLevel(player, ArcanumEnchantments.SLIDE) <= 0
                || player.isInWater() || player.isFallFlying() || player.isPassenger()) {
            reset();
            return;
        }

        boolean onGround = player.onGround();
        boolean sneak = client.options.keyShift.isDown();
        Vec3 motion = player.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);

        if (wasOnGround && !onGround && player.isSprinting() && motion.y > 0.0D) {
            sprintJumped = true;
            graceTicks = 0;
        }
        if (!onGround && horizontal > 0.05D) {
            airSpeed = horizontal;
            airDir = new Vec3(motion.x / horizontal, 0.0D, motion.z / horizontal);
        }
        if (onGround && sprintJumped && !sliding) {
            if (++graceTicks > LANDING_GRACE_TICKS) {
                sprintJumped = false;
                pending = false;
            }
        }

        if (sneak && !wasSneaking && sprintJumped && !sliding) {
            pending = true;
        }

        if (pending && onGround && !sliding) {
            double start = Math.max(horizontal, airSpeed * 0.9D);
            if (start >= MIN_START_SPEED && airDir.lengthSqr() > 0.0D) {
                sliding = true;
                slideTicks = 0;
                speed = Math.min(MAX_START_SPEED, start * 1.1D);
                dir = horizontal > 0.05D ? new Vec3(motion.x / horizontal, 0.0D, motion.z / horizontal) : airDir;
            }
            pending = false;
            sprintJumped = false;
        }

        if (sliding) {
            if (!sneak || !onGround || slideTicks > MAX_SLIDE_TICKS || speed < END_SPEED || player.horizontalCollision) {
                sliding = false;
            } else {
                speed *= FRICTION;
                player.setDeltaMovement(dir.x * speed, motion.y, dir.z * speed);
                slideTicks++;
            }
        }

        wasOnGround = onGround;
        wasSneaking = sneak;
    }

    private static void reset() {
        wasOnGround = true;
        wasSneaking = false;
        sprintJumped = false;
        pending = false;
        sliding = false;
        graceTicks = 0;
    }
}
