package com.aura.lamplight.folio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FlameStrikeSwingPayload() implements CustomPacketPayload {

    public static final FlameStrikeSwingPayload INSTANCE = new FlameStrikeSwingPayload();
    public static final Type<FlameStrikeSwingPayload> TYPE =
        new Type<>(Folio.id("flame_strike_swing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FlameStrikeSwingPayload> CODEC =
        StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
    }
}
