package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record PhantomSlashPayload(int casterId, Vec3 from, Vec3 to, float yaw, boolean leftHanded,
                                  int targetId, boolean followUp)
        implements CustomPacketPayload {

    public static final Type<PhantomSlashPayload> TYPE = new Type<>(Folio.id("phantom_slash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhantomSlashPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PhantomSlashPayload::casterId,
        Vec3.STREAM_CODEC, PhantomSlashPayload::from,
        Vec3.STREAM_CODEC, PhantomSlashPayload::to,
        ByteBufCodecs.FLOAT, PhantomSlashPayload::yaw,
        ByteBufCodecs.BOOL, PhantomSlashPayload::leftHanded,
        ByteBufCodecs.VAR_INT, PhantomSlashPayload::targetId,
        ByteBufCodecs.BOOL, PhantomSlashPayload::followUp,
        PhantomSlashPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
