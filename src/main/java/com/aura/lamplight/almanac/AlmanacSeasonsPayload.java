package com.aura.lamplight.almanac;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AlmanacSeasonsPayload(boolean enabled) implements CustomPacketPayload {

    public static final Type<AlmanacSeasonsPayload> TYPE = new Type<>(Almanac.id("seasons_rule"));

    public static final StreamCodec<ByteBuf, AlmanacSeasonsPayload> CODEC =
            ByteBufCodecs.BOOL.map(AlmanacSeasonsPayload::new, AlmanacSeasonsPayload::enabled);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
