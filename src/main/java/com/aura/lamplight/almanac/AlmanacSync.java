package com.aura.lamplight.almanac;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AlmanacSync(AlmanacSettings settings) implements CustomPacketPayload {

	public static final Type<AlmanacSync> TYPE = new Type<>(Almanac.id("settings"));

	public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, AlmanacSync> CODEC =
			AlmanacSettings.CODEC.map(AlmanacSync::new, AlmanacSync::settings);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				ServerPlayNetworking.send(handler.player, new AlmanacSync(AlmanacConfig.get().toSettings())));
	}
}
