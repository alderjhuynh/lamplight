package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.slipstream.SlipstreamHandler;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class DodgeRollHandler {
    private static final Identifier ANIMATION = Puppeteer.id("dodge_roll");

    private DodgeRollHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.DodgeRollPayload.TYPE, (payload, context) ->
                context.server().execute(() -> tryRoll(context.player(), payload.yaw())));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> gate(player));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> gate(player));
        UseItemCallback.EVENT.register((player, level, hand) -> gate(player));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> gate(player));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> gate(player));
    }

    private static InteractionResult gate(Player player) {
        return player instanceof ServerPlayer && ZephyrState.isActive(player)
                ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    private static void tryRoll(ServerPlayer player, float yaw) {
        if (!Float.isFinite(yaw) || !canRoll(player)) return;
        ItemStack piece = ZephyrState.wornPiece(player);
        if (piece.isEmpty() || player.getCooldowns().isOnCooldown(piece)) return;

        FolioCastHandler.cancelHold(player, true);
        FolioCastHandler.cancel(player, true);
        SlipstreamHandler.stopDrawing(player);
        player.stopUsingItem();

        player.getCooldowns().addCooldown(piece, ZephyrState.COOLDOWN_TICKS);
        ZephyrState.start(player, yaw);
        player.applyPostImpulseGraceTime(ZephyrState.ROLL_TICKS);
        com.aura.lamplight.puppeteer.PlayerActionAnimations.cancel(player);
        PlayerAnimationTracker.playOnce(player, ANIMATION);

        ServerLevel level = (ServerLevel) player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.4F, 1.5F);
    }

    private static boolean canRoll(ServerPlayer player) {
        return player.isAlive()
                && player.onGround()
                && !player.isSpectator()
                && !player.isPassenger()
                && !player.isSleeping()
                && !player.isFallFlying()
                && !player.getAbilities().flying
                && !player.isInWater()
                && !player.isInLava()
                && !StunHandler.isStunned(player)
                && !Frozen.is(player)
                && !ZephyrState.isCoolingDown(player, MovementTuning.LATENCY_TOLERANCE_TICKS);
    }
}
