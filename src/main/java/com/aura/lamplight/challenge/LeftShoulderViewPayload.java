package com.aura.lamplight.challenge;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record LeftShoulderViewPayload() implements CustomPacketPayload {
	public static final LeftShoulderViewPayload INSTANCE = new LeftShoulderViewPayload();
	public static final Type<LeftShoulderViewPayload> TYPE = new Type<>(Lamplight.id("left_shoulder_view"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LeftShoulderViewPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
