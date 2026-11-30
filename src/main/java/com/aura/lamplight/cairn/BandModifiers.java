package com.aura.lamplight.cairn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class BandModifiers {
	public static final BandModifier DEEP_CAVE = (level, mob) ->
		mob.getY() < CairnConfig.get().deepCaveBelowY && !level.canSeeSky(mob.blockPosition());

	public static final BandModifier NEAR_CHALLENGE_STRUCTURE = (level, mob) ->
		ChallengeStructures.isNear(level, mob.blockPosition(), CairnConfig.get().challengeStructureRadius);

	private static final List<BandModifier> MODIFIERS = new CopyOnWriteArrayList<>(List.of(DEEP_CAVE, NEAR_CHALLENGE_STRUCTURE));

	private BandModifiers() {
	}

	public static void register(BandModifier modifier) {
		MODIFIERS.add(modifier);
	}

	public static int countHits(ServerLevel level, Mob mob, int cap) {
		if (cap <= 0) {
			return 0;
		}
		int hits = 0;
		for (BandModifier modifier : MODIFIERS) {
			if (modifier.applies(level, mob) && ++hits >= cap) {
				break;
			}
		}
		return hits;
	}
}
