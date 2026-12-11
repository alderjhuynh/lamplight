package com.aura.lamplight.almanac;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public record AlmanacSync(AlmanacSettings settings) implements CustomPacketPayload {

	public static final Type<AlmanacSync> TYPE = new Type<>(Almanac.id("settings"));

	public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, AlmanacSync> CODEC =
			AlmanacSettings.CODEC.map(AlmanacSync::new, AlmanacSync::settings);

	private static boolean lastSeasons = true;

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void initialize() {
		AlmanacGameRules.init();
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AlmanacSeasonsPayload.TYPE, AlmanacSeasonsPayload.CODEC);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayNetworking.send(handler.player, new AlmanacSync(AlmanacConfig.get().toSettings()));
			ServerPlayNetworking.send(handler.player, new AlmanacSeasonsPayload(seasonsRule(server)));
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 != 0) {
				return;
			}
			final boolean now = seasonsRule(server);
			if (now == lastSeasons) {
				return;
			}
			lastSeasons = now;
			final AlmanacSeasonsPayload payload = new AlmanacSeasonsPayload(now);
			for (final ServerPlayer player : server.getPlayerList().getPlayers()) {
				ServerPlayNetworking.send(player, payload);
			}
		});
	}

	private static boolean seasonsRule(final MinecraftServer server) {
		return server.overworld().getGameRules().get(AlmanacGameRules.SEASONS);
	}
}
