package com.aura.lamplight.puppeteer.emote;

import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.animation.AnimationDefinition;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import com.aura.lamplight.puppeteer.network.EmoteRequestPayload;
import com.aura.lamplight.puppeteer.network.HowlSoundPayload;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class EmoteManager {
    private EmoteManager() {}

    private static final int SETTLE_TICKS = 5;
    private static final int HOWL_SOUND_DELAY_TICKS = 20;
    private static final double MOVE_TOLERANCE_SQR = 0.2D * 0.2D;

    private static final class Active {
        final Emote emote;
        final long startedAt;
        final ServerLevel level;
        Vec3 anchor;
        boolean sneakWasDown;
        boolean howlPlayed;

        Active(final Emote emote, final ServerPlayer player) {
            this.emote = emote;
            this.level = player.level();
            this.startedAt = level.getGameTime();
            this.anchor = player.position();
        }
    }

    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(EmoteRequestPayload.TYPE, EmoteRequestPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EmoteRequestPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> request(player, payload.emoteId()));
        });
    }

    public static boolean isEmoting(final ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static void request(final ServerPlayer player, final Identifier id) {
        Emote emote = Emotes.byId(id);
        if (emote == null || AnimationDefinitions.byId(id) == null) {
            return;
        }
        Active current = ACTIVE.get(player.getUUID());
        if (current != null && current.emote.id().equals(id)) {
            if (emote.type() == Emote.Type.HELD) {
                stop(player);
            }
            return;
        }
        if (!canEmote(player) || player.isShiftKeyDown()) {
            player.sendOverlayMessage(Component.translatable("message.lamplight.emote.unavailable"));
            return;
        }
        stop(player);
        if (emote.type() == Emote.Type.HELD) {
            PlayerAnimationTracker.hold(player, id);
        } else {
            PlayerAnimationTracker.playOnce(player, id);
        }
        Active started = new Active(emote, player);
        ACTIVE.put(player.getUUID(), started);
        playHowlIfDue(player, started, 0L);
    }

    private static void playHowlIfDue(final ServerPlayer player, final Active active, final long elapsed) {
        if (active.howlPlayed || elapsed < HOWL_SOUND_DELAY_TICKS
            || !active.emote.id().equals(Puppeteer.id("howling"))) {
            return;
        }
        active.howlPlayed = true;
        HowlSoundPayload payload = new HowlSoundPayload(player.getId());
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(viewer, payload);
        }
    }

    public static void stop(final ServerPlayer player) {
        Active active = ACTIVE.remove(player.getUUID());
        if (active != null) {
            PlayerAnimationTracker.release(player, active.emote.id());
        }
    }

    public static void onReleased(final ServerPlayer player, final Identifier id) {
        Active active = ACTIVE.get(player.getUUID());
        if (active != null && active.emote.id().equals(id)) {
            ACTIVE.remove(player.getUUID());
        }
    }

    public static void forget(final UUID uuid) {
        ACTIVE.remove(uuid);
    }

    public static void tick(final ServerPlayer player) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) {
            return;
        }
        AnimationDefinition definition = AnimationDefinitions.byId(active.emote.id());
        if (definition == null || player.level() != active.level || !canEmote(player)) {
            stop(player);
            return;
        }
        long elapsed = active.level.getGameTime() - active.startedAt;
        if (active.emote.type() == Emote.Type.ONE_SHOT && elapsed > definition.lengthTicks()) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        boolean sneaking = player.isShiftKeyDown();
        boolean sneakPressed = sneaking && !active.sneakWasDown;
        active.sneakWasDown = sneaking;
        if (elapsed <= SETTLE_TICKS) {
            active.anchor = player.position();
        }
        if (sneakPressed || player.position().distanceToSqr(active.anchor) > MOVE_TOLERANCE_SQR) {
            stop(player);
            return;
        }
        playHowlIfDue(player, active, elapsed);
    }

    private static boolean canEmote(final ServerPlayer player) {
        return player.isAlive()
            && !player.isSpectator()
            && !player.isSleeping()
            && !player.isPassenger()
            && player.onGround()
            && !player.isInWater()
            && !player.isSwimming()
            && !player.isVisuallyCrawling()
            && !player.isFallFlying()
            && !player.getAbilities().flying
            && !player.isUsingItem();
    }
}
