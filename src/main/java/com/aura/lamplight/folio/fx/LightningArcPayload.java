package com.aura.lamplight.folio.fx;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record LightningArcPayload(
    double fromX, double fromY, double fromZ,
    double toX, double toY, double toZ,
    float width, int seed
) implements CustomPacketPayload {

    public static final Type<LightningArcPayload> TYPE = new Type<>(Folio.id("lightning_arc"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LightningArcPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeDouble(p.fromX);
            buf.writeDouble(p.fromY);
            buf.writeDouble(p.fromZ);
            buf.writeDouble(p.toX);
            buf.writeDouble(p.toY);
            buf.writeDouble(p.toZ);
            buf.writeFloat(p.width);
            buf.writeInt(p.seed);
        },
        buf -> new LightningArcPayload(
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readFloat(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
