package com.aura.lamplight.arcanum.client.ability;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class GlideCamera {
    private static final float FLOW_MAX_BANK = 24.0F;
    private static final float JET_MAX_BANK = 17.0F;

    private static final float FLOW_INPUT_BANK = 13.0F;
    private static final float JET_INPUT_BANK = 18.0F;

    private static final float FLOW_TURN_BANK = 6.5F;
    private static final float JET_TURN_BANK = 5.0F;

    private static final float FLOW_RESPONSE = 0.14F;
    private static final float JET_RESPONSE = 0.24F;
    private static final float RELEASE_RESPONSE = 0.10F;

    private static final float FLOW_FOV_BOOST = 5.5F;
    private static final float JET_FOV_BOOST = 9.0F;
    private static final float FOV_RESPONSE = 0.10F;

    private static final float MIN_BANK_SPEED = 0.12F;
    private static final float FULL_BANK_SPEED = 1.2F;
    private static final float MAX_HEADING_STEP = 20.0F;

    private enum Mode {
        NONE,
        FLOW,
        JET
    }

    private static Mode mode = Mode.NONE;

    private static float previousRoll;
    private static float roll;
    private static float fovBoost;

    private static float previousHeading;
    private static boolean hasHeading;
    private static float turnRate;

    private static float driftAge;

    private static float frameRollRadians;

    private GlideCamera() {
    }

    public static void tick(Minecraft client) {
        previousRoll = roll;

        LocalPlayer player = client.player;
        Mode active = activeMode(player);

        if (active == Mode.NONE) {
            mode = Mode.NONE;
            hasHeading = false;
            turnRate *= 0.5F;
            roll += (0.0F - roll) * RELEASE_RESPONSE;
            if (Math.abs(roll) < 0.01F) {
                roll = 0.0F;
            }
            fovBoost += (0.0F - fovBoost) * FOV_RESPONSE;
            if (fovBoost < 0.01F) {
                fovBoost = 0.0F;
            }
            return;
        }

        mode = active;

        Vec3 velocity = player.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        float speedFactor = Mth.clamp(
                (float) ((horizontalSpeed - MIN_BANK_SPEED) / (FULL_BANK_SPEED - MIN_BANK_SPEED)),
                0.0F, 1.0F);

        float heading = (float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z));

        if (!hasHeading || horizontalSpeed < MIN_BANK_SPEED) {
            previousHeading = heading;
            hasHeading = true;
        }

        float headingStep = Mth.wrapDegrees(heading - previousHeading);
        previousHeading = heading;

        if (Math.abs(headingStep) > MAX_HEADING_STEP) {
            headingStep = 0.0F;
        }
        turnRate += (headingStep - turnRate) * 0.35F;

        boolean flow = active == Mode.FLOW;
        float maxBank = flow ? FLOW_MAX_BANK : JET_MAX_BANK;

        float strafe = player.input.getMoveVector().x;
        float inputBank = -strafe * (flow ? FLOW_INPUT_BANK : JET_INPUT_BANK);
        float turnBank = turnRate * (flow ? FLOW_TURN_BANK : JET_TURN_BANK);

        float targetBank = Mth.clamp(inputBank + turnBank, -maxBank, maxBank) * speedFactor;

        if (flow) {
            driftAge += 1.0F;
            targetBank += Mth.sin(driftAge * 0.09F) * 0.7F * speedFactor;
        } else {
            driftAge = 0.0F;
        }

        float response = flow ? FLOW_RESPONSE : JET_RESPONSE;
        roll += (targetBank - roll) * response;

        float targetFov = (flow ? FLOW_FOV_BOOST : JET_FOV_BOOST) * speedFactor;
        fovBoost += (targetFov - fovBoost) * FOV_RESPONSE;
    }

    private static Mode activeMode(LocalPlayer player) {
        if (player == null) {
            return Mode.NONE;
        }
        if (FlowGlide.isGliding) {
            return Mode.FLOW;
        }
        if (JetGlide.isGliding) {
            return Mode.JET;
        }
        return Mode.NONE;
    }

    public static void prepareFrame(float partialTick) {
        Minecraft client = Minecraft.getInstance();
        if (!client.options.getCameraType().isFirstPerson()) {
            frameRollRadians = 0.0F;
            return;
        }

        float partial = Mth.clamp(partialTick, 0.0F, 1.0F);
        float interpolated = Mth.lerp(partial, previousRoll, roll);
        frameRollRadians = (float) Math.toRadians(interpolated);
    }

    public static float cameraRollRadians() {
        return frameRollRadians;
    }

    public static float fovMultiplier() {
        if (fovBoost <= 0.001F) {
            return 1.0F;
        }
        int baseFov = Minecraft.getInstance().options.fov().get();
        return 1.0F + fovBoost / Math.max(1, baseFov);
    }

    public static boolean isGliding() {
        return mode != Mode.NONE;
    }
}
