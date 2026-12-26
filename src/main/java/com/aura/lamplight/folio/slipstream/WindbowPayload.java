package com.aura.lamplight.folio.slipstream;

import com.aura.lamplight.folio.Folio;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record WindbowPayload(int action) implements CustomPacketPayload {

    public static final int DRAW = 0;
    public static final int RELEASE = 1;
    public static final int CANCEL = 2;

    public static final Type<WindbowPayload> TYPE = new Type<>(Folio.id("windbow"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WindbowPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, WindbowPayload::action, WindbowPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
