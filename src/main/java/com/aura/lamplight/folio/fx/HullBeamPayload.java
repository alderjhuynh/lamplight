package com.aura.lamplight.folio.fx;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HullBeamPayload(
    double x, double y, double z,
    float dx, float dy, float dz,
    float length, float radius,
    int coreArgb, int hullArgb,
    int life, float spin, int style
) implements CustomPacketPayload {

    public static final int BEAM = 0;
    public static final int CUBE = 1;
    public static final int RISING = 2;

    public static final Type<HullBeamPayload> TYPE = new Type<>(Folio.id("hull_beam"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HullBeamPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
            buf.writeFloat(p.dx);
            buf.writeFloat(p.dy);
            buf.writeFloat(p.dz);
            buf.writeFloat(p.length);
            buf.writeFloat(p.radius);
            buf.writeInt(p.coreArgb);
            buf.writeInt(p.hullArgb);
            buf.writeVarInt(p.life);
            buf.writeFloat(p.spin);
            buf.writeVarInt(p.style);
        },
        buf -> new HullBeamPayload(
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readFloat(), buf.readFloat(), buf.readFloat(),
            buf.readFloat(), buf.readFloat(),
            buf.readInt(), buf.readInt(),
            buf.readVarInt(), buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
