package com.aura.lamplight.folio;

import com.aura.lamplight.folio.spell.AimRay;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AimUpdatePayload(Optional<AimRay> aim) implements CustomPacketPayload {
    public static final Type<AimUpdatePayload> TYPE = new Type<>(Folio.id("aim_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AimUpdatePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.optional(AimRay.CODEC), AimUpdatePayload::aim, AimUpdatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
    }
}
