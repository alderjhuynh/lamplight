package com.aura.lamplight.arcanum.network;

import com.aura.lamplight.arcanum.Arcanum;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public final class ArcanumPackets {
    private ArcanumPackets() {}

    public record GlidePayload() implements CustomPacketPayload {
        public static final Type<GlidePayload> TYPE = new Type<>(Arcanum.id("glide"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GlidePayload> CODEC =
                StreamCodec.unit(new GlidePayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record JetBoostPayload(int ticks) implements CustomPacketPayload {
        public static final Type<JetBoostPayload> TYPE = new Type<>(Arcanum.id("jet_boost"));
        public static final StreamCodec<RegistryFriendlyByteBuf, JetBoostPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, JetBoostPayload::ticks, JetBoostPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record AerodynamicsPayload(boolean boosted) implements CustomPacketPayload {
        public static final Type<AerodynamicsPayload> TYPE = new Type<>(Arcanum.id("aerodynamics"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AerodynamicsPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, AerodynamicsPayload::boosted, AerodynamicsPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record MovementPosePayload(boolean sliding, boolean waveDashing) implements CustomPacketPayload {
        public static final Type<MovementPosePayload> TYPE = new Type<>(Arcanum.id("movement_pose"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MovementPosePayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, MovementPosePayload::sliding,
                        ByteBufCodecs.BOOL, MovementPosePayload::waveDashing, MovementPosePayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DashPayload(boolean backwards) implements CustomPacketPayload {
        public static final Type<DashPayload> TYPE = new Type<>(Arcanum.id("dash"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DashPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, DashPayload::backwards, DashPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DodgeRollPayload(float yaw) implements CustomPacketPayload {
        public static final Type<DodgeRollPayload> TYPE = new Type<>(Arcanum.id("dodge_roll"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DodgeRollPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.FLOAT, DodgeRollPayload::yaw, DodgeRollPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SidestepPayload(int direction) implements CustomPacketPayload {
        public static final Type<SidestepPayload> TYPE = new Type<>(Arcanum.id("sidestep"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SidestepPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, SidestepPayload::direction, SidestepPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DoubleJumpPayload() implements CustomPacketPayload {
        public static final Type<DoubleJumpPayload> TYPE = new Type<>(Arcanum.id("double_jump"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DoubleJumpPayload> CODEC =
                StreamCodec.unit(new DoubleJumpPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FlowGlidePayload() implements CustomPacketPayload {
        public static final Type<FlowGlidePayload> TYPE = new Type<>(Arcanum.id("flow_glide"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FlowGlidePayload> CODEC =
                StreamCodec.unit(new FlowGlidePayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WallRunPayload(int phase, int wallDir) implements CustomPacketPayload {
        public static final int START = 0;
        public static final int KEEP = 1;
        public static final int END = 2;

        public static final Type<WallRunPayload> TYPE = new Type<>(Arcanum.id("wall_run"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WallRunPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, WallRunPayload::phase,
                        ByteBufCodecs.VAR_INT, WallRunPayload::wallDir,
                        WallRunPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SkimPayload(int phase, int mode) implements CustomPacketPayload {
        public static final int START = 0;
        public static final int KEEP = 1;
        public static final int END = 2;

        public static final int MODE_SKIM = 0;

        public static final Type<SkimPayload> TYPE = new Type<>(Arcanum.id("skim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SkimPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, SkimPayload::phase,
                        ByteBufCodecs.VAR_INT, SkimPayload::mode,
                        SkimPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record KnockbackBlendPayload(double pushX, double pushZ) implements CustomPacketPayload {
        public static final Type<KnockbackBlendPayload> TYPE = new Type<>(Arcanum.id("knockback_blend"));
        public static final StreamCodec<RegistryFriendlyByteBuf, KnockbackBlendPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.DOUBLE, KnockbackBlendPayload::pushX,
                        ByteBufCodecs.DOUBLE, KnockbackBlendPayload::pushZ,
                        KnockbackBlendPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record StunPayload(int ticks) implements CustomPacketPayload {
        public static final Type<StunPayload> TYPE = new Type<>(Arcanum.id("stun"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StunPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, StunPayload::ticks, StunPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ResonanceProbePayload(BlockPos pos) implements CustomPacketPayload {
        public static final Type<ResonanceProbePayload> TYPE = new Type<>(Arcanum.id("resonance_probe"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ResonanceProbePayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeBlockPos(p.pos()),
                buf -> new ResonanceProbePayload(buf.readBlockPos()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ResonanceDisplayPayload(BlockPos pos, boolean table,
                                          int rawPotency, int disciplineShelves, int capstoneShelves,
                                          List<StatMeta> locked,
                                          int shelfPotency, boolean shelfDiscipline, boolean shelfCapstone,
                                          List<String> shelfRoles, List<StatMeta> shelfAttuned,
                                          int shelfEnchantedSlots, int shelfPlainSlots, int shelfOtherSlots,
                                          BlockPos tablePos) implements CustomPacketPayload {
        public static final Type<ResonanceDisplayPayload> TYPE = new Type<>(Arcanum.id("resonance_display"));
        private static final int MAX_STATS = 256;
        private static final int MAX_ROLES = 16;

        public record StatMeta(String id, int copies, int maxStuffedLevel, int dedicatedShelves, int maxLevel) {}

        public static final StreamCodec<RegistryFriendlyByteBuf, ResonanceDisplayPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeBoolean(p.table());
                    buf.writeVarInt(p.rawPotency());
                    buf.writeVarInt(p.disciplineShelves());
                    buf.writeVarInt(p.capstoneShelves());
                    writeStats(buf, p.locked());
                    buf.writeVarInt(p.shelfPotency());
                    buf.writeBoolean(p.shelfDiscipline());
                    buf.writeBoolean(p.shelfCapstone());
                    int roleCount = Math.min(p.shelfRoles().size(), MAX_ROLES);
                    buf.writeVarInt(roleCount);
                    for (int i = 0; i < roleCount; i++) buf.writeUtf(p.shelfRoles().get(i));
                    writeStats(buf, p.shelfAttuned());
                    buf.writeVarInt(p.shelfEnchantedSlots());
                    buf.writeVarInt(p.shelfPlainSlots());
                    buf.writeVarInt(p.shelfOtherSlots());
                    buf.writeBlockPos(p.tablePos());
                },
                buf -> {
                    BlockPos pos = buf.readBlockPos();
                    boolean table = buf.readBoolean();
                    int rawPotency = buf.readVarInt();
                    int discipline = buf.readVarInt();
                    int capstone = buf.readVarInt();
                    List<StatMeta> locked = readStats(buf);
                    int shelfPotency = buf.readVarInt();
                    boolean shelfDiscipline = buf.readBoolean();
                    boolean shelfCapstone = buf.readBoolean();
                    int roleCount = Math.min(buf.readVarInt(), MAX_ROLES);
                    List<String> roles = new ArrayList<>(roleCount);
                    for (int i = 0; i < roleCount; i++) roles.add(buf.readUtf());
                    List<StatMeta> shelfAttuned = readStats(buf);
                    int enchanted = buf.readVarInt();
                    int plain = buf.readVarInt();
                    int other = buf.readVarInt();
                    BlockPos tablePos = buf.readBlockPos();
                    return new ResonanceDisplayPayload(pos, table, rawPotency, discipline, capstone, locked,
                            shelfPotency, shelfDiscipline, shelfCapstone, roles, shelfAttuned,
                            enchanted, plain, other, tablePos);
                });

        private static void writeStats(RegistryFriendlyByteBuf buf, List<StatMeta> stats) {
            int n = Math.min(stats.size(), MAX_STATS);
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                StatMeta m = stats.get(i);
                buf.writeUtf(m.id());
                buf.writeVarInt(m.copies());
                buf.writeVarInt(m.maxStuffedLevel());
                buf.writeVarInt(m.dedicatedShelves());
                buf.writeVarInt(m.maxLevel());
            }
        }

        private static List<StatMeta> readStats(RegistryFriendlyByteBuf buf) {
            int n = Math.min(buf.readVarInt(), MAX_STATS);
            List<StatMeta> stats = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                stats.add(new StatMeta(buf.readUtf(), buf.readVarInt(), buf.readVarInt(),
                        buf.readVarInt(), buf.readVarInt()));
            }
            return stats;
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ResonanceSyncPayload(int containerId, int enchantSeed, BlockPos tablePos,
                                       int disciplineShelves, int capstoneShelves,
                                       List<OptionMeta> options) implements CustomPacketPayload {
        public static final Type<ResonanceSyncPayload> TYPE = new Type<>(Arcanum.id("resonance_sync"));

        public record OptionMeta(int kind, String enchantId, int copies) {}

        public static final StreamCodec<RegistryFriendlyByteBuf, ResonanceSyncPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.containerId());
                    buf.writeInt(p.enchantSeed());
                    buf.writeBlockPos(p.tablePos());
                    buf.writeVarInt(p.disciplineShelves());
                    buf.writeVarInt(p.capstoneShelves());
                    buf.writeVarInt(p.options().size());
                    for (OptionMeta m : p.options()) {
                        buf.writeVarInt(m.kind());
                        buf.writeUtf(m.enchantId());
                        buf.writeVarInt(m.copies());
                    }
                },
                buf -> {
                    int container = buf.readVarInt();
                    int seed = buf.readInt();
                    BlockPos pos = buf.readBlockPos();
                    int discipline = buf.readVarInt();
                    int capstone = buf.readVarInt();
                    int n = Math.min(buf.readVarInt(), 3);
                    List<OptionMeta> list = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        list.add(new OptionMeta(buf.readVarInt(), buf.readUtf(), buf.readVarInt()));
                    }
                    return new ResonanceSyncPayload(container, seed, pos, discipline, capstone, list);
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
