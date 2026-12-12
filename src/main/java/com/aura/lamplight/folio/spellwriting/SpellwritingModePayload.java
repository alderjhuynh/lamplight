package com.aura.lamplight.folio.spellwriting;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.EnchantmentMenu;

public record SpellwritingModePayload(boolean spellwriting) implements CustomPacketPayload {
    public static final Type<SpellwritingModePayload> TYPE = new Type<>(Folio.id("spellwriting_mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellwritingModePayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.BOOL, SpellwritingModePayload::spellwriting, SpellwritingModePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                if (player.containerMenu instanceof EnchantmentMenu menu && menu instanceof SpellwritingMenu table) {
                    table.lamplight$setSpellwriting(payload.spellwriting());
                }
            });
        });
    }
}
