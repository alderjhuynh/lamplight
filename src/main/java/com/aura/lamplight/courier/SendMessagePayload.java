package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SendMessagePayload(UUID clientId, UUID to, String text) implements CustomPacketPayload {

	public static final Type<SendMessagePayload> TYPE = new Type<>(Lamplight.id("courier_send"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SendMessagePayload> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, SendMessagePayload::clientId,
			UUIDUtil.STREAM_CODEC, SendMessagePayload::to,
			ByteBufCodecs.stringUtf8(CourierRules.WIRE_TEXT_LENGTH), SendMessagePayload::text,
			SendMessagePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
