package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SendResultPayload(UUID clientId, Result result, long seq) implements CustomPacketPayload {

	public enum Result {
		OK, EMPTY, TOO_LONG, RATE_LIMITED, UNKNOWN_RECIPIENT, SELF;

		private static final Result[] VALUES = values();

		static Result byOrdinal(int ordinal) {
			return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : EMPTY;
		}
	}

	public static final Type<SendResultPayload> TYPE = new Type<>(Lamplight.id("courier_result"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SendResultPayload> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, SendResultPayload::clientId,
			ByteBufCodecs.VAR_INT.map(Result::byOrdinal, Result::ordinal), SendResultPayload::result,
			ByteBufCodecs.VAR_LONG, SendResultPayload::seq,
			SendResultPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
