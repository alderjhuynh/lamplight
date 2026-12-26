package com.aura.lamplight.folio.slipstream;

import com.aura.lamplight.folio.Folio;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SlipstreamEventPayload(int entityId, int kind) implements CustomPacketPayload {

    public static final int CAST = 0;
    public static final int RELEASE = 1;
    public static final int TRAIL = 2;

    public static final Type<SlipstreamEventPayload> TYPE = new Type<>(Folio.id("slipstream_event"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SlipstreamEventPayload> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlipstreamEventPayload::entityId,
            ByteBufCodecs.VAR_INT, SlipstreamEventPayload::kind,
            SlipstreamEventPayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
