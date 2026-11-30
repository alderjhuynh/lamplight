package com.aura.lamplight.cairn;

import com.aura.lamplight.cairn.ability.BandAbilities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public final class BandAssigner {
	private BandAssigner() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register(BandAssigner::onLoad);
	}

	private static void onLoad(Entity entity, ServerLevel level) {
		if (!(entity instanceof Mob mob)) {
			return;
		}
		try {
			process(mob, level);
		} catch (RuntimeException e) {
			Cairn.LOGGER.error("Failed to band {} at {}", mob.getType(), mob.blockPosition(), e);
		}
	}

	static void process(Mob mob, ServerLevel level) {
		if (!BandEligibility.isEligible(mob)) {
			return;
		}
		if (Bands.hasBand(mob)) {
			BandStats.ensure(mob, Bands.getBand(mob));
			return;
		}
		int band = BandResolver.resolve(level, mob);
		Bands.setBand(mob, band);
		BandStats.apply(mob, band);
		BandGear.apply(mob, band);
		BandAbilities.onAssigned(mob, band);
	}
}
