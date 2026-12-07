package com.aura.lamplight.apostasy.cataclysm;

import com.aura.lamplight.apostasy.Apostasy;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CataclysmSyncPayload(CataclysmSnapshot snapshot) implements CustomPacketPayload {
	public static final Type<CataclysmSyncPayload> TYPE = new Type<>(Apostasy.id("cataclysm_sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CataclysmSyncPayload> CODEC = StreamCodec.composite(
		CataclysmSnapshot.STREAM_CODEC, CataclysmSyncPayload::snapshot,
		CataclysmSyncPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
