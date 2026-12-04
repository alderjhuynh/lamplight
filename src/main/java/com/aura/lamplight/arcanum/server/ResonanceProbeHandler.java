package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ResonanceModel;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Analysis;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.EnchantStat;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.ShelfReport;
import com.aura.lamplight.arcanum.enchantment.ResonanceScanner;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ResonanceProbeHandler {
    private static final double MAX_DISTANCE_SQR = 8.0 * 8.0;

    private ResonanceProbeHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.ResonanceProbePayload.TYPE,
                (payload, context) -> context.server().execute(() -> handle(context.player(), payload.pos())));
    }

    private static void handle(ServerPlayer player, BlockPos pos) {
        if (!(player.level() instanceof ServerLevel level)) return;
        if (player.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_DISTANCE_SQR) return;

        BlockState state = level.getBlockState(pos);
        boolean tableTarget = state.is(Blocks.ENCHANTING_TABLE);
        boolean shelfTarget = state.is(Blocks.CHISELED_BOOKSHELF);
        if (!tableTarget && !shelfTarget) return;

        BlockPos tablePos = tableTarget
                ? pos
                : ResonanceScanner.findTableForShelf(level, pos, player.position());
        if (tablePos == null) return;

        ResonanceScanner.RegistryCatalog catalog = new ResonanceScanner.RegistryCatalog(
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
        Analysis analysis = ResonanceScanner.scan(level, tablePos, catalog);

        ArcanumPackets.ResonanceDisplayPayload response;
        if (tableTarget) {
            response = new ArcanumPackets.ResonanceDisplayPayload(pos, true,
                    analysis.rawPotency(), analysis.disciplineShelves(), analysis.capstoneShelves(),
                    metas(analysis.locked()),
                    0, false, false, List.of(), List.of(), 0, 0, 0, tablePos);
        } else {
            ShelfReport report = ResonanceModel.inspectShelf(ResonanceScanner.readShelf(level, pos), catalog);
            response = new ArcanumPackets.ResonanceDisplayPayload(pos, false,
                    analysis.rawPotency(), analysis.disciplineShelves(), analysis.capstoneShelves(),
                    metas(analysis.locked()),
                    report.potency(), report.discipline(), report.capstone(),
                    List.copyOf(report.disciplineRoles()), metas(report.attuned()),
                    report.enchantedSlots(), report.plainSlots(), report.otherSlots(), tablePos);
        }
        ServerPlayNetworking.send(player, response);
    }

    private static List<ArcanumPackets.ResonanceDisplayPayload.StatMeta> metas(Map<String, EnchantStat> stats) {
        List<ArcanumPackets.ResonanceDisplayPayload.StatMeta> out = new ArrayList<>(stats.size());
        for (EnchantStat stat : stats.values()) {
            out.add(new ArcanumPackets.ResonanceDisplayPayload.StatMeta(stat.id(), stat.copies(),
                    stat.maxStuffedLevel(), stat.dedicatedShelves(), stat.maxLevel()));
        }
        return out;
    }
}
