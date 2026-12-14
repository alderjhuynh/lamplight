package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncRequestPayload(long afterSeq) implements CustomPacketPayload {

	public static final Type<SyncRequestPayload> TYPE = new Type<>(Lamplight.id("courier_sync_request"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SyncRequestPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_LONG, SyncRequestPayload::afterSeq,
			SyncRequestPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
