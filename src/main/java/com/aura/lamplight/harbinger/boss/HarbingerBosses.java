package com.aura.lamplight.harbinger.boss;

import com.aura.lamplight.harbinger.Harbinger;
import com.aura.lamplight.harbinger.registry.HarbingerEntities;
import com.aura.lamplight.harbinger.sandworm.SandwormEntity;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import org.jspecify.annotations.Nullable;

public final class HarbingerBosses {
	private static final Map<Identifier, BossDefinition> DEFINITIONS = new LinkedHashMap<>();

	public static final BossDefinition SANDWORM = register(BossDefinition.inStructure(
			Harbinger.id("sandworm"),
			HarbingerEntities.SANDWORM,
			BuiltinStructures.DESERT_PYRAMID,
			SandwormEntity.SCALING,
			600,
			12,
			22));

	private HarbingerBosses() {
	}

	public static BossDefinition register(BossDefinition definition) {
		if (DEFINITIONS.putIfAbsent(definition.id(), definition) != null) {
			throw new IllegalStateException("Duplicate boss definition: " + definition.id());
		}
		return definition;
	}

	public static @Nullable BossDefinition get(Identifier id) {
		return DEFINITIONS.get(id);
	}

	public static Collection<BossDefinition> all() {
		return Collections.unmodifiableCollection(DEFINITIONS.values());
	}

	public static @Nullable BossDefinition findSummonable(ServerLevel level, ServerPlayer player) {
		for (BossDefinition definition : DEFINITIONS.values()) {
			if (definition.summonCondition().test(level, player)) {
				return definition;
			}
		}
		return null;
	}

	public static void bootstrap() {
	}
}
