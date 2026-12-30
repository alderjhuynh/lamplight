package com.aura.lamplight.puppeteer.network;

import com.aura.lamplight.puppeteer.Puppeteer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HowlSoundPayload(int entityId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<HowlSoundPayload> TYPE =
        new CustomPacketPayload.Type<>(Puppeteer.id("howl_sound"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HowlSoundPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        HowlSoundPayload::entityId,
        HowlSoundPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
