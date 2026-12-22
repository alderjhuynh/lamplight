package com.aura.lamplight.folio;

import com.aura.lamplight.folio.spell.AimRay;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ReleaseSpellPayload(Optional<AimRay> aim) implements CustomPacketPayload {
    public static final Type<ReleaseSpellPayload> TYPE = new Type<>(Folio.id("release_spell"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ReleaseSpellPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.optional(AimRay.CODEC), ReleaseSpellPayload::aim, ReleaseSpellPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
    }
}
