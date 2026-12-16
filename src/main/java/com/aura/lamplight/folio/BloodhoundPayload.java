package com.aura.lamplight.folio;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BloodhoundPayload(boolean active, boolean located, UUID quarry, BlockPos pos)
        implements CustomPacketPayload {

    public static final Type<BloodhoundPayload> TYPE = new Type<>(Folio.id("bloodhound"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BloodhoundPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, BloodhoundPayload::active,
                    ByteBufCodecs.BOOL, BloodhoundPayload::located,
                    UUIDUtil.STREAM_CODEC, BloodhoundPayload::quarry,
                    BlockPos.STREAM_CODEC, BloodhoundPayload::pos,
                    BloodhoundPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
