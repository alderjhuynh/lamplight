package com.aura.lamplight.challenge;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SnapToShoulderPayload() implements CustomPacketPayload {
	public static final SnapToShoulderPayload INSTANCE = new SnapToShoulderPayload();
	public static final Type<SnapToShoulderPayload> TYPE = new Type<>(Lamplight.id("snap_to_shoulder"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SnapToShoulderPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
