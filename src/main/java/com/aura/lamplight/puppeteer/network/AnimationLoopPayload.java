package com.aura.lamplight.puppeteer.network;

import com.aura.lamplight.puppeteer.Puppeteer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AnimationLoopPayload(Identifier animationId, int startTick) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<AnimationLoopPayload> TYPE =
        new CustomPacketPayload.Type<>(Puppeteer.id("animation_loop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimationLoopPayload> STREAM_CODEC = StreamCodec.composite(
        Identifier.STREAM_CODEC,
        AnimationLoopPayload::animationId,
        ByteBufCodecs.VAR_INT,
        AnimationLoopPayload::startTick,
        AnimationLoopPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
