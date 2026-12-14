package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DeliverPayload(CourierMessage message) implements CustomPacketPayload {

	public static final Type<DeliverPayload> TYPE = new Type<>(Lamplight.id("courier_deliver"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DeliverPayload> CODEC = StreamCodec.composite(
			CourierCodecs.STREAM, DeliverPayload::message,
			DeliverPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
