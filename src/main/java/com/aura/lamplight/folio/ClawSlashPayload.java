package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ClawSlashPayload(int entityId, float yaw, float pitch, int step, boolean mirrored)
        implements CustomPacketPayload {

    public static final Type<ClawSlashPayload> TYPE = new Type<>(Folio.id("claw_slash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClawSlashPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ClawSlashPayload::entityId,
        ByteBufCodecs.FLOAT, ClawSlashPayload::yaw,
        ByteBufCodecs.FLOAT, ClawSlashPayload::pitch,
        ByteBufCodecs.VAR_INT, ClawSlashPayload::step,
        ByteBufCodecs.BOOL, ClawSlashPayload::mirrored,
        ClawSlashPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
