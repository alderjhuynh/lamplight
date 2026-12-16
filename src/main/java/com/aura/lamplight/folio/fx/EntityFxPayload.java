package com.aura.lamplight.folio.fx;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record EntityFxPayload(int entityId, int kind, String source, int argb, int ticks)
        implements CustomPacketPayload {

    public static final Type<EntityFxPayload> TYPE = new Type<>(Folio.id("entity_fx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EntityFxPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EntityFxPayload::entityId,
            ByteBufCodecs.VAR_INT, EntityFxPayload::kind,
            ByteBufCodecs.STRING_UTF8, EntityFxPayload::source,
            ByteBufCodecs.INT, EntityFxPayload::argb,
            ByteBufCodecs.VAR_INT, EntityFxPayload::ticks,
            EntityFxPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
