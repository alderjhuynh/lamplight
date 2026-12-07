package com.aura.lamplight.apostasy.fx;

import com.aura.lamplight.apostasy.Apostasy;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScreenShakePayload(float intensity, int durationTicks, float frequency, int envelope) implements CustomPacketPayload {
	public static final int ENVELOPE_DECAY = 0;
	public static final int ENVELOPE_SWELL = 1;
	public static final int ENVELOPE_SUSTAIN = 2;

	public static final Type<ScreenShakePayload> TYPE = new Type<>(Apostasy.id("screen_shake"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ScreenShakePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.FLOAT, ScreenShakePayload::intensity,
		ByteBufCodecs.VAR_INT, ScreenShakePayload::durationTicks,
		ByteBufCodecs.FLOAT, ScreenShakePayload::frequency,
		ByteBufCodecs.VAR_INT, ScreenShakePayload::envelope,
		ScreenShakePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
