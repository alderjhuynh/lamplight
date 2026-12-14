package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncBatchPayload(List<CourierMessage> messages, boolean more) implements CustomPacketPayload {

	public static final Type<SyncBatchPayload> TYPE = new Type<>(Lamplight.id("courier_sync_batch"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SyncBatchPayload> CODEC = StreamCodec.composite(
			CourierCodecs.STREAM.apply(ByteBufCodecs.list(CourierRules.SYNC_BATCH)), SyncBatchPayload::messages,
			ByteBufCodecs.BOOL, SyncBatchPayload::more,
			SyncBatchPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
