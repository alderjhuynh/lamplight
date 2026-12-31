package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record CrimsonStepPayload(int entityId, Vec3 from, Vec3 to, int faceTarget, boolean arrived)
        implements CustomPacketPayload {

    public static final Type<CrimsonStepPayload> TYPE = new Type<>(Folio.id("crimson_step"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrimsonStepPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CrimsonStepPayload::entityId,
                    Vec3.STREAM_CODEC, CrimsonStepPayload::from,
                    Vec3.STREAM_CODEC, CrimsonStepPayload::to,
                    ByteBufCodecs.VAR_INT, CrimsonStepPayload::faceTarget,
                    ByteBufCodecs.BOOL, CrimsonStepPayload::arrived,
                    CrimsonStepPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
