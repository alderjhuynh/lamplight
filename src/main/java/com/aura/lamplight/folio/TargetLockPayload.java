package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TargetLockPayload(int entityId) implements CustomPacketPayload {
    public static final Type<TargetLockPayload> TYPE = new Type<>(Folio.id("target_lock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TargetLockPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, TargetLockPayload::entityId, TargetLockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
    }
}
