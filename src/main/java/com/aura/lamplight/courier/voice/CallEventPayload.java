package com.aura.lamplight.courier.voice;

import com.aura.lamplight.Lamplight;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CallEventPayload(Event event, UUID callId, UUID peer, String peerName) implements CustomPacketPayload {

	public enum Event {
		INCOMING,
		RINGING,
		CONNECTED,
		PEER_MUTED,
		PEER_UNMUTED,

		DECLINED,
		BUSY,
		UNAVAILABLE,
		NO_ANSWER,
		MISSED,
		CANCELLED,
		HUNG_UP,
		RATE_LIMITED,
		SELF;

		private static final Event[] VALUES = values();

		static Event byOrdinal(int ordinal) {
			return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : HUNG_UP;
		}

		public boolean endsCall() {
			return this.ordinal() >= DECLINED.ordinal();
		}
	}

	public static final Type<CallEventPayload> TYPE = new Type<>(Lamplight.id("courier_call_event"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CallEventPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.map(Event::byOrdinal, Event::ordinal), CallEventPayload::event,
			UUIDUtil.STREAM_CODEC, CallEventPayload::callId,
			UUIDUtil.STREAM_CODEC, CallEventPayload::peer,
			ByteBufCodecs.stringUtf8(32), CallEventPayload::peerName,
			CallEventPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
