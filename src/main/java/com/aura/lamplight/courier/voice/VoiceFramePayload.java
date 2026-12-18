package com.aura.lamplight.courier.voice;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record VoiceFramePayload(int seq, byte[] opus) implements CustomPacketPayload {

	public static final Type<VoiceFramePayload> TYPE = new Type<>(Lamplight.id("courier_voice_frame"));

	public static final StreamCodec<RegistryFriendlyByteBuf, VoiceFramePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, VoiceFramePayload::seq,
			ByteBufCodecs.byteArray(VoiceRules.MAX_FRAME_BYTES), VoiceFramePayload::opus,
			VoiceFramePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
