package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import com.aura.lamplight.courier.SendResultPayload.Result;
import com.aura.lamplight.courier.voice.VoiceCalls;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

public class Courier implements ModInitializer {
	private static final int SEND_BURST = 5;
	private static final long SEND_MILLIS_PER_TOKEN = 2000L;
	private static final int SYNC_BURST = 4;
	private static final long SYNC_MILLIS_PER_TOKEN = 1000L;

	private static final Map<UUID, CourierRules.Throttle> SEND_THROTTLES = new HashMap<>();
	private static final Map<UUID, CourierRules.Throttle> SYNC_THROTTLES = new HashMap<>();

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(SendMessagePayload.TYPE, SendMessagePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SyncRequestPayload.TYPE, SyncRequestPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SendResultPayload.TYPE, SendResultPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DeliverPayload.TYPE, DeliverPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SyncBatchPayload.TYPE, SyncBatchPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(SendMessagePayload.TYPE, (payload, context) ->
				context.server().execute(() -> handleSend(context.server(), context.player(), payload)));
		ServerPlayNetworking.registerGlobalReceiver(SyncRequestPayload.TYPE, (payload, context) ->
				context.server().execute(() -> handleSync(context.server(), context.player(), payload)));

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.getPlayer().getUUID();
			SEND_THROTTLES.remove(id);
			SYNC_THROTTLES.remove(id);
		});
		VoiceCalls.init();
		Lamplight.LOGGER.info("[courier] common init");
	}

	private static void handleSend(MinecraftServer server, ServerPlayer sender, SendMessagePayload payload) {
		UUID senderId = sender.getUUID();
		long now = System.currentTimeMillis();

		CourierRules.Throttle throttle = SEND_THROTTLES.computeIfAbsent(senderId,
				id -> new CourierRules.Throttle(SEND_BURST, SEND_MILLIS_PER_TOKEN, now));
		if (!throttle.tryAcquire(now)) {
			reply(sender, payload, Result.RATE_LIMITED, 0L);
			return;
		}
		if (payload.to().equals(senderId)) {
			reply(sender, payload, Result.SELF, 0L);
			return;
		}
		String text = CourierRules.sanitize(payload.text());
		if (text.isEmpty()) {
			reply(sender, payload, Result.EMPTY, 0L);
			return;
		}
		if (text.length() > CourierRules.MAX_TEXT_LENGTH) {
			reply(sender, payload, Result.TOO_LONG, 0L);
			return;
		}
		Optional<String> recipientName = knownPlayerName(server, payload.to());
		if (recipientName.isEmpty()) {
			reply(sender, payload, Result.UNKNOWN_RECIPIENT, 0L);
			return;
		}

		CourierMessage message = MailStore.get(server).append(
				senderId, sender.getPlainTextName(), payload.to(), recipientName.get(), now, text);

		reply(sender, payload, Result.OK, message.seq());
		DeliverPayload live = new DeliverPayload(message);
		sendIfAble(sender, live);
		sendIfAble(server.getPlayerList().getPlayer(payload.to()), live);
	}

	private static void handleSync(MinecraftServer server, ServerPlayer player, SyncRequestPayload payload) {
		long now = System.currentTimeMillis();
		CourierRules.Throttle throttle = SYNC_THROTTLES.computeIfAbsent(player.getUUID(),
				id -> new CourierRules.Throttle(SYNC_BURST, SYNC_MILLIS_PER_TOKEN, now));
		if (!throttle.tryAcquire(now)) {
			return;
		}
		List<CourierMessage> batch = MailStore.get(server).since(
				player.getUUID(), Math.max(0L, payload.afterSeq()), CourierRules.SYNC_BATCH);
		sendIfAble(player, new SyncBatchPayload(batch, batch.size() >= CourierRules.SYNC_BATCH));
	}

	private static Optional<String> knownPlayerName(MinecraftServer server, UUID id) {
		ServerPlayer online = server.getPlayerList().getPlayer(id);
		if (online != null) {
			return Optional.of(online.getPlainTextName());
		}
		return server.services().nameToIdCache().get(id).map(NameAndId::name);
	}

	private static void reply(ServerPlayer to, SendMessagePayload request, Result result, long seq) {
		sendIfAble(to, new SendResultPayload(request.clientId(), result, seq));
	}

	private static void sendIfAble(ServerPlayer player, CustomPacketPayload payload) {
		if (player != null && ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
