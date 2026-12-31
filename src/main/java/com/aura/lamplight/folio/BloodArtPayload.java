package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record BloodArtPayload(int entityId, int kind, Vec3 a, Vec3 b, int ticks) implements CustomPacketPayload {
    public static final int DASH = 1;
    public static final int SWEEP = 2;
    public static final int GHOST = 5; 

    public static final Type<BloodArtPayload> TYPE = new Type<>(Folio.id("blood_art"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BloodArtPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, BloodArtPayload::entityId,
                    ByteBufCodecs.VAR_INT, BloodArtPayload::kind,
                    Vec3.STREAM_CODEC, BloodArtPayload::a,
                    Vec3.STREAM_CODEC, BloodArtPayload::b,
                    ByteBufCodecs.VAR_INT, BloodArtPayload::ticks,
                    BloodArtPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
