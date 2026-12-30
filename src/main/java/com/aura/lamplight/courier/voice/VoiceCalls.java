package com.aura.lamplight.courier.voice;

import com.aura.lamplight.courier.CourierRules;
import com.aura.lamplight.courier.voice.CallBook.Call;
import com.aura.lamplight.courier.voice.CallBook.Dialed;
import com.aura.lamplight.courier.voice.CallBook.Phase;
import com.aura.lamplight.courier.voice.CallEventPayload.Event;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class VoiceCalls {

	private static final CallBook BOOK = new CallBook();
	private static final Map<UUID, CourierRules.Throttle> COMMAND_THROTTLES = new HashMap<>();

	private static final Map<UUID, UUID> RELAY_TARGET = new ConcurrentHashMap<>();
	private static final Map<UUID, ServerPlayer> ENDPOINTS = new ConcurrentHashMap<>();
	private static final Map<UUID, CourierRules.Throttle> FRAME_THROTTLES = new ConcurrentHashMap<>();

	private static final int ENDPOINT_REFRESH_TICKS = 4;
	private static final int EXPIRY_CHECK_TICKS = 20;

	private VoiceCalls() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(CallCommandPayload.TYPE, CallCommandPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CallEventPayload.TYPE, CallEventPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(VoiceFramePayload.TYPE, VoiceFramePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(VoiceFramePayload.TYPE, VoiceFramePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(CallCommandPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handleCommand(context.server(), context.player(), payload)));
		ServerPlayNetworking.registerGlobalReceiver(VoiceFramePayload.TYPE, (payload, context) ->
				relayFrame(context.player().getUUID(), payload));

		ServerTickEvents.END_SERVER_TICK.register(VoiceCalls::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.getPlayer().getUUID();
			BOOK.dropPlayer(id).ifPresent(call -> finish(server, call, id, true));
			COMMAND_THROTTLES.remove(id);
			FRAME_THROTTLES.remove(id);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
	}

	private static void reset() {
		BOOK.clear();
		RELAY_TARGET.clear();
		ENDPOINTS.clear();
		FRAME_THROTTLES.clear();
		COMMAND_THROTTLES.clear();
	}

	private static void handleCommand(MinecraftServer server, ServerPlayer player, CallCommandPayload cmd) {
		long now = System.currentTimeMillis();
		UUID self = player.getUUID();
		boolean urgent = cmd.action() == CallCommandPayload.Action.HANG_UP
				|| cmd.action() == CallCommandPayload.Action.DECLINE;
		if (!urgent) {
			CourierRules.Throttle throttle = COMMAND_THROTTLES.computeIfAbsent(self, id -> new CourierRules.Throttle(
					VoiceRules.COMMAND_BURST, VoiceRules.COMMAND_MILLIS_PER_TOKEN, now));
			if (!throttle.tryAcquire(now)) {
				if (cmd.action() == CallCommandPayload.Action.DIAL) {
					send(player, Event.RATE_LIMITED, CallCommandPayload.NONE, cmd.peer(), "");
				}
				return;
			}
		}

		switch (cmd.action()) {
			case DIAL -> dial(server, player, cmd.peer(), now);
			case ACCEPT -> {
				com.aura.lamplight.puppeteer.PlayerActionAnimations.play(player, "phone_answer", net.minecraft.world.InteractionHand.MAIN_HAND);
				accept(server, player, cmd.callId(), now);
			}
			case DECLINE, HANG_UP -> BOOK.end(self, cmd.callId()).ifPresent(call -> {
				com.aura.lamplight.puppeteer.PlayerActionAnimations.play(player, "phone_decline", net.minecraft.world.InteractionHand.MAIN_HAND);
				finish(server, call, self, false);
			});
			case MUTE -> {
				com.aura.lamplight.puppeteer.PlayerActionAnimations.play(player, "phone_mute", net.minecraft.world.InteractionHand.MAIN_HAND);
				relayMute(server, self, Event.PEER_MUTED);
			}
			case UNMUTE -> {
				com.aura.lamplight.puppeteer.PlayerActionAnimations.play(player, "phone_mute", net.minecraft.world.InteractionHand.MAIN_HAND);
				relayMute(server, self, Event.PEER_UNMUTED);
			}
			case INVALID -> {
			}
		}
	}

	private static void dial(MinecraftServer server, ServerPlayer caller, UUID calleeId, long now) {
		ServerPlayer callee = server.getPlayerList().getPlayer(calleeId);
		if (callee == null || !ServerPlayNetworking.canSend(callee, CallEventPayload.TYPE)) {
			send(caller, Event.UNAVAILABLE, CallCommandPayload.NONE, calleeId, "");
			return;
		}
		Dialed dialed = BOOK.dial(caller.getUUID(), calleeId, now);
		switch (dialed.result()) {
			case SELF -> send(caller, Event.SELF, CallCommandPayload.NONE, calleeId, "");
			case CALLER_BUSY, CALLEE_BUSY ->
					send(caller, Event.BUSY, CallCommandPayload.NONE, calleeId, callee.getPlainTextName());
			case OK -> {
				Call call = dialed.call();
				send(caller, Event.RINGING, call.id(), calleeId, callee.getPlainTextName());
				send(callee, Event.INCOMING, call.id(), caller.getUUID(), caller.getPlainTextName());
			}
		}
	}

	private static void accept(MinecraftServer server, ServerPlayer callee, UUID callId, long now) {
		BOOK.accept(callee.getUUID(), callId, now).ifPresent(call -> {
			ServerPlayer caller = server.getPlayerList().getPlayer(call.caller());
			if (caller == null) {
				BOOK.end(callee.getUUID(), callId);
				send(callee, Event.CANCELLED, callId, call.caller(), "");
				return;
			}
			RELAY_TARGET.put(call.caller(), call.callee());
			RELAY_TARGET.put(call.callee(), call.caller());
			ENDPOINTS.put(call.caller(), caller);
			ENDPOINTS.put(call.callee(), callee);
			send(caller, Event.CONNECTED, call.id(), call.callee(), callee.getPlainTextName());
			send(callee, Event.CONNECTED, call.id(), call.caller(), caller.getPlainTextName());
		});
	}

	private static void relayMute(MinecraftServer server, UUID self, Event event) {
		UUID peerId = BOOK.relayTarget(self);
		if (peerId == null) {
			return;
		}
		ServerPlayer peer = server.getPlayerList().getPlayer(peerId);
		ServerPlayer me = server.getPlayerList().getPlayer(self);
		if (peer != null && me != null) {
			send(peer, event, BOOK.callOf(self).map(Call::id).orElse(CallCommandPayload.NONE), self,
					me.getPlainTextName());
		}
	}

	private static void finish(MinecraftServer server, Call call, UUID leaver, boolean disconnected) {
		forget(call);
		UUID otherId = call.peerOf(leaver);
		ServerPlayer other = server.getPlayerList().getPlayer(otherId);
		if (other == null) {
			return;
		}
		boolean leaverIsCaller = call.caller().equals(leaver);
		Event event;
		if (call.phase() == Phase.ACTIVE) {
			event = Event.HUNG_UP;
		} else if (leaverIsCaller) {
			event = Event.CANCELLED;
		} else {
			event = disconnected ? Event.UNAVAILABLE : Event.DECLINED;
		}
		ServerPlayer leaverPlayer = server.getPlayerList().getPlayer(leaver);
		send(other, event, call.id(), leaver, leaverPlayer == null ? "" : leaverPlayer.getPlainTextName());
	}

	private static void forget(Call call) {
		RELAY_TARGET.remove(call.caller());
		RELAY_TARGET.remove(call.callee());
		ENDPOINTS.remove(call.caller());
		ENDPOINTS.remove(call.callee());
	}

	private static void relayFrame(UUID speaker, VoiceFramePayload frame) {
		UUID listener = RELAY_TARGET.get(speaker);
		if (listener == null || frame.opus().length == 0) {
			return;
		}
		long now = System.currentTimeMillis();
		CourierRules.Throttle throttle = FRAME_THROTTLES.computeIfAbsent(speaker, id -> new CourierRules.Throttle(
				VoiceRules.FRAME_BURST, VoiceRules.FRAME_MILLIS_PER_TOKEN, now));
		if (!throttle.tryAcquire(now)) {
			return;
		}
		ServerPlayer target = ENDPOINTS.get(listener);
		if (target != null) {
			ServerPlayNetworking.send(target, frame);
		}
	}

	private static void tick(MinecraftServer server) {
		int ticks = server.getTickCount();
		if (ticks % EXPIRY_CHECK_TICKS == 0) {
			for (Call call : BOOK.expire(System.currentTimeMillis(), VoiceRules.RING_TIMEOUT_MILLIS)) {
				ServerPlayer caller = server.getPlayerList().getPlayer(call.caller());
				ServerPlayer callee = server.getPlayerList().getPlayer(call.callee());
				if (caller != null) {
					send(caller, Event.NO_ANSWER, call.id(), call.callee(),
							callee == null ? "" : callee.getPlainTextName());
				}
				if (callee != null) {
					send(callee, Event.MISSED, call.id(), call.caller(),
							caller == null ? "" : caller.getPlainTextName());
				}
			}
		}
		if (ticks % ENDPOINT_REFRESH_TICKS == 0 && !ENDPOINTS.isEmpty()) {
			for (UUID id : ENDPOINTS.keySet()) {
				ServerPlayer current = server.getPlayerList().getPlayer(id);
				if (current != null) {
					ENDPOINTS.put(id, current);
				}
			}
		}
	}

	private static void send(ServerPlayer to, Event event, UUID callId, UUID peer, String peerName) {
		CustomPacketPayload payload = new CallEventPayload(event, callId, peer, peerName);
		if (ServerPlayNetworking.canSend(to, payload.type())) {
			ServerPlayNetworking.send(to, payload);
		}
	}
}
