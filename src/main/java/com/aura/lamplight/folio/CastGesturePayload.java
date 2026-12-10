package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CastGesturePayload(String spell, int stage, int holdTicks) implements CustomPacketPayload {

    public static final Type<CastGesturePayload> TYPE = new Type<>(Folio.id("cast_gesture"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CastGesturePayload> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CastGesturePayload::spell,
            ByteBufCodecs.VAR_INT, CastGesturePayload::stage,
            ByteBufCodecs.VAR_INT, CastGesturePayload::holdTicks,
            CastGesturePayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
