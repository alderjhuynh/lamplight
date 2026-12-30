package com.aura.lamplight.puppeteer.network;

import com.aura.lamplight.puppeteer.Puppeteer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record EmoteRequestPayload(Identifier emoteId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<EmoteRequestPayload> TYPE =
        new CustomPacketPayload.Type<>(Puppeteer.id("emote_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EmoteRequestPayload> STREAM_CODEC = StreamCodec.composite(
        Identifier.STREAM_CODEC,
        EmoteRequestPayload::emoteId,
        EmoteRequestPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
