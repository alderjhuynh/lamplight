package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.network.PlayerActionPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.HitResult;

public final class LocalActionDetector {
    private LocalActionDetector() {}

    private static final int HOLD_REFRESH_TICKS = 8;

    private static boolean lastJumpDown = false;
    private static boolean jumpSent = false;

    private static boolean lastAttackDown = false;
    private static int attackRefreshCounter = 0;

   private static boolean attackParityLeft = true;
    private static boolean parityAttackDown = false;

    public static boolean isOffhandAttackTurn() {
        return attackParityLeft;
    }

    private static boolean lastSwapOffhandDown = false;
    private static boolean lastInspectDown = false;

    private static int airborneTicks = 0;

    public static void initialize() {
        ClientTickEvents.START_CLIENT_TICK.register(LocalActionDetector::onClientTickStart);
        ClientTickEvents.END_CLIENT_TICK.register(LocalActionDetector::onClientTick);
    }

    private static void onClientTickStart(final Minecraft client) {
        if (client.player == null) {
            attackParityLeft = true;
            parityAttackDown = false;
            return;
        }
        if (client.player.isDeadOrDying()) {
            parityAttackDown = false;
            return;
        }
        boolean down = client.options.keyAttack.isDown();
        if (down && !parityAttackDown) {
            attackParityLeft = !attackParityLeft;
        }
        parityAttackDown = down;
    }

    private static void onClientTick(final Minecraft client) {
        if (client.player == null || client.player.isDeadOrDying()) {
            airborneTicks = 0;
            lastJumpDown = false;
            jumpSent = false;
            lastAttackDown = false;
            attackRefreshCounter = 0;
            lastSwapOffhandDown = false;
            return;
        }

        var options = client.options;
        boolean jumpDown = options.keyJump.isDown();
        boolean onGround = client.player.onGround();
        boolean attacking = options.keyAttack.isDown();
        boolean swappingOffhand = options.keySwapOffhand.isDown();

        if (swappingOffhand && !lastSwapOffhandDown) {
            send("swap_offhand");
        }
        lastSwapOffhandDown = swappingOffhand;

        boolean inspecting = com.aura.lamplight.puppeteer.fpanims.FpAnimsClient.CUSTOM_KEY != null
            && com.aura.lamplight.puppeteer.fpanims.FpAnimsClient.CUSTOM_KEY.isDown();
        if (inspecting && !lastInspectDown && !client.player.getMainHandItem().isEmpty()) {
            send("inspect");
        }
        lastInspectDown = inspecting;
        
        boolean freshPress = jumpDown && !lastJumpDown;
        lastJumpDown = jumpDown;
        if (jumpDown && !onGround) {
            if (!jumpSent || freshPress) {
                send("jump");
            }
            jumpSent = true;
        } else {
            jumpSent = false;
        }

        if (onGround) {
            if (airborneTicks >= 3) {
                send("land");
            }
            airborneTicks = 0;
        } else {
            airborneTicks++;
        }

        if (attacking) {
            if (!lastAttackDown) {
                lastAttackDown = true;
                attackRefreshCounter = 0;
                boolean chopping = client.player.getMainHandItem().is(ItemTags.AXES)
                        && client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK;
                send(chopping ? "attack_hold" : "attack");
            } else {
                attackRefreshCounter++;
                if (attackRefreshCounter >= HOLD_REFRESH_TICKS) {
                    attackRefreshCounter = 0;
                    send("attack_hold");
                }
            }
        } else {
            lastAttackDown = false;
            attackRefreshCounter = 0;
        }
    }

    private static void send(final String action) {
        ClientPlayNetworking.send(new PlayerActionPayload(action));
    }
}
