package com.aura.lamplight.folio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record GaleWheelPayload(int entityId, int spellLevel, int ticks) implements CustomPacketPayload {

    public static final Type<GaleWheelPayload> TYPE = new Type<>(Folio.id("gale_wheel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GaleWheelPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, GaleWheelPayload::entityId,
        ByteBufCodecs.VAR_INT, GaleWheelPayload::spellLevel,
        ByteBufCodecs.VAR_INT, GaleWheelPayload::ticks,
        GaleWheelPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
