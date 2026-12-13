package com.aura.lamplight.harbinger.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public record BossDefinition(
		Identifier id,
		EntityType<? extends HarbingerBossEntity> type,
		SummonCondition summonCondition,
		BossScaling scaling,
		int omenDurationTicks,
		int spawnMinDistance,
		int spawnMaxDistance) {

	@FunctionalInterface
	public interface SummonCondition {
		boolean test(ServerLevel level, ServerPlayer player);
	}

	public static SummonCondition insideStructure(ResourceKey<Structure> structure, boolean requireEnclosed) {
		return (level, player) -> {
			BlockPos pos = player.blockPosition();
			StructureStart start = level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(structure));
			if (!start.isValid()) {
				return false;
			}
			return !requireEnclosed || !level.canSeeSky(pos.above());
		};
	}

	public static BossDefinition inStructure(
			Identifier id,
			EntityType<? extends HarbingerBossEntity> type,
			ResourceKey<Structure> structure,
			BossScaling scaling,
			int omenDurationTicks,
			int spawnMinDistance,
			int spawnMaxDistance) {
		return new BossDefinition(id, type, insideStructure(structure, true), scaling, omenDurationTicks, spawnMinDistance, spawnMaxDistance);
	}
}
