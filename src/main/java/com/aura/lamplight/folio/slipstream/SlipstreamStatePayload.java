package com.aura.lamplight.folio.slipstream;

import com.aura.lamplight.folio.Folio;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SlipstreamStatePayload(int entityId, int remainingTicks, int drawTicks) implements CustomPacketPayload {

    public static final Type<SlipstreamStatePayload> TYPE = new Type<>(Folio.id("slipstream_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SlipstreamStatePayload> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlipstreamStatePayload::entityId,
            ByteBufCodecs.VAR_INT, SlipstreamStatePayload::remainingTicks,
            ByteBufCodecs.VAR_INT, SlipstreamStatePayload::drawTicks,
            SlipstreamStatePayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
