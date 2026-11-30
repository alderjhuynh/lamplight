package com.aura.lamplight.cairn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class ChallengeStructures {
	private static final Set<Identifier> CODE_IDS = ConcurrentHashMap.newKeySet();
	private static final Set<Identifier> CODE_TAGS = ConcurrentHashMap.newKeySet();

	private ChallengeStructures() {
	}

	public static void add(Identifier structureId) {
		CODE_IDS.add(structureId);
	}

	public static void addTag(Identifier structureTagId) {
		CODE_TAGS.add(structureTagId);
	}

	public static boolean isNear(ServerLevel level, BlockPos pos, double radius) {
		CairnConfig cfg = CairnConfig.get();
		List<Identifier> cfgIds = cfg.challengeStructureIds();
		List<Identifier> cfgTags = cfg.challengeStructureTags();
		if (CODE_IDS.isEmpty() && CODE_TAGS.isEmpty() && cfgIds.isEmpty() && cfgTags.isEmpty()) {
			return false;
		}

		Registry<Structure> registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Predicate<Holder<Structure>> listed = holder -> matches(holder, cfgIds, cfgTags);
		Predicate<Structure> matcher = structure -> registry.get(registry.getId(structure)).map(listed::test).orElse(false);

		int r = (int) Math.ceil(radius);
		int minCx = (pos.getX() - r) >> 4;
		int maxCx = (pos.getX() + r) >> 4;
		int minCz = (pos.getZ() - r) >> 4;
		int maxCz = (pos.getZ() + r) >> 4;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					continue;
				}
				for (StructureStart start : level.structureManager().startsForStructure(new ChunkPos(cx, cz), matcher)) {
					if (!start.isValid()) {
						continue;
					}
					for (StructurePiece piece : start.getPieces()) {
						if (piece.getBoundingBox().inflatedBy(r).isInside(pos)) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	private static boolean matches(Holder<Structure> holder, List<Identifier> cfgIds, List<Identifier> cfgTags) {
		for (Identifier id : CODE_IDS) {
			if (holder.is(id)) return true;
		}
		for (Identifier id : cfgIds) {
			if (holder.is(id)) return true;
		}
		for (Identifier id : CODE_TAGS) {
			if (holder.is(TagKey.create(Registries.STRUCTURE, id))) return true;
		}
		for (Identifier id : cfgTags) {
			if (holder.is(TagKey.create(Registries.STRUCTURE, id))) return true;
		}
		return false;
	}
}
