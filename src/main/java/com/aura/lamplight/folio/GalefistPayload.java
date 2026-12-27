package com.aura.lamplight.folio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record GalefistPayload(int entityId, int stage, float power, Vec3 pos, Vec3 dir, int blockState)
    implements CustomPacketPayload {

    public static final int CHARGE = 0;
    public static final int PUNCH = 1;
    public static final int HIT_ENTITY = 2;
    public static final int HIT_BLOCK = 3;
    public static final int WHIFF = 4;
    public static final int CANCEL = 5;

    public static final Type<GalefistPayload> TYPE = new Type<>(Folio.id("galefist"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GalefistPayload> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GalefistPayload::entityId,
            ByteBufCodecs.VAR_INT, GalefistPayload::stage,
            ByteBufCodecs.FLOAT, GalefistPayload::power,
            Vec3.STREAM_CODEC, GalefistPayload::pos,
            Vec3.STREAM_CODEC, GalefistPayload::dir,
            ByteBufCodecs.VAR_INT, GalefistPayload::blockState,
            GalefistPayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
