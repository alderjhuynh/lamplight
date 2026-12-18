package com.aura.lamplight.courier.voice;

import com.aura.lamplight.Lamplight;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CallCommandPayload(Action action, UUID callId, UUID peer) implements CustomPacketPayload {

	public static final UUID NONE = new UUID(0L, 0L);

	public enum Action {
		DIAL,
		ACCEPT,
		DECLINE,
		HANG_UP,
		MUTE,
		UNMUTE,
		INVALID;

		private static final Action[] VALUES = values();

		static Action byOrdinal(int ordinal) {
			return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : INVALID;
		}
	}

	public static final Type<CallCommandPayload> TYPE = new Type<>(Lamplight.id("courier_call_command"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CallCommandPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.map(Action::byOrdinal, Action::ordinal), CallCommandPayload::action,
			UUIDUtil.STREAM_CODEC, CallCommandPayload::callId,
			UUIDUtil.STREAM_CODEC, CallCommandPayload::peer,
			CallCommandPayload::new);

	public static CallCommandPayload dial(UUID peer) {
		return new CallCommandPayload(Action.DIAL, NONE, peer);
	}

	public static CallCommandPayload on(Action action, UUID callId) {
		return new CallCommandPayload(action, callId, NONE);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
