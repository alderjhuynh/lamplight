package com.aura.lamplight.courier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public final class CourierCodecs {
	private CourierCodecs() {
	}

	public static final Codec<CourierMessage> PERSISTENT = RecordCodecBuilder.create(instance ->
			instance.group(
					Codec.LONG.fieldOf("seq").forGetter(CourierMessage::seq),
					UUIDUtil.CODEC.fieldOf("from").forGetter(CourierMessage::from),
					Codec.STRING.fieldOf("from_name").forGetter(CourierMessage::fromName),
					UUIDUtil.CODEC.fieldOf("to").forGetter(CourierMessage::to),
					Codec.STRING.fieldOf("to_name").forGetter(CourierMessage::toName),
					Codec.LONG.fieldOf("sent_at").forGetter(CourierMessage::sentAtMillis),
					Codec.STRING.fieldOf("text").forGetter(CourierMessage::text))
					.apply(instance, CourierMessage::new));

	public static final StreamCodec<ByteBuf, CourierMessage> STREAM = StreamCodec.composite(
			ByteBufCodecs.VAR_LONG, CourierMessage::seq,
			UUIDUtil.STREAM_CODEC, CourierMessage::from,
			ByteBufCodecs.stringUtf8(32), CourierMessage::fromName,
			UUIDUtil.STREAM_CODEC, CourierMessage::to,
			ByteBufCodecs.stringUtf8(32), CourierMessage::toName,
			ByteBufCodecs.LONG, CourierMessage::sentAtMillis,
			ByteBufCodecs.stringUtf8(CourierRules.MAX_TEXT_LENGTH), CourierMessage::text,
			CourierMessage::new);
}
