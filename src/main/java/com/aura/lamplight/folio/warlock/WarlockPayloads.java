package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.Folio;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class WarlockPayloads {
    private WarlockPayloads() {}

    public record Open(float yaw, double x, double y, double z, int pactCost, int breakCost, int breakShards)
        implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Folio.id("communion_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.yaw);
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeVarInt(p.pactCost);
                buf.writeVarInt(p.breakCost);
                buf.writeVarInt(p.breakShards);
            },
            buf -> new Open(buf.readFloat(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Closed() implements CustomPacketPayload {
        public static final Type<Closed> TYPE = new Type<>(Folio.id("communion_closed"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Closed> CODEC = StreamCodec.unit(new Closed());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record View(int god) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Folio.id("communion_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, View::god, View::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Confirm(int god, boolean breaking) implements CustomPacketPayload {
        public static final Type<Confirm> TYPE = new Type<>(Folio.id("communion_confirm"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Confirm> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Confirm::god, ByteBufCodecs.BOOL, Confirm::breaking, Confirm::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ChooseSpells(List<Identifier> spells) implements CustomPacketPayload {
        public static final Type<ChooseSpells> TYPE = new Type<>(Folio.id("communion_spells"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ChooseSpells> CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC.apply(ByteBufCodecs.list(WarlockRules.SPELL_SLOTS)), ChooseSpells::spells,
            ChooseSpells::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Leave() implements CustomPacketPayload {
        public static final Type<Leave> TYPE = new Type<>(Folio.id("communion_leave"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Leave> CODEC = StreamCodec.unit(new Leave());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DevotionUnlock(String node) implements CustomPacketPayload {
        public static final Type<DevotionUnlock> TYPE = new Type<>(Folio.id("devotion_unlock"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DevotionUnlock> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, DevotionUnlock::node, DevotionUnlock::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Closed.TYPE, Closed.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(View.TYPE, View.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Confirm.TYPE, Confirm.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ChooseSpells.TYPE, ChooseSpells.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Leave.TYPE, Leave.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DevotionUnlock.TYPE, DevotionUnlock.CODEC);
    }
}
