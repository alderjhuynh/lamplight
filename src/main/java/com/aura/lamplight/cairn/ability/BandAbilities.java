package com.aura.lamplight.cairn.ability;

import com.aura.lamplight.cairn.CairnConfig;
import com.aura.lamplight.mixin.cairn.CreeperAccessor;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;

public final class BandAbilities {
	private BandAbilities() {
	}

	public static boolean active(int band) {
		CairnConfig cfg = CairnConfig.get();
		return cfg.abilitiesEnabled && band >= cfg.abilityMinBand;
	}

	public static void onAssigned(Mob mob, int band) {
		if (!active(band)) {
			return;
		}
		CairnConfig cfg = CairnConfig.get();
		if (mob instanceof Creeper creeper) {
			CreeperAccessor accessor = (CreeperAccessor) (Object) creeper;
			accessor.cairn$setMaxSwell(cfg.atInt(cfg.creeperFuseTicks, band));
			accessor.cairn$setExplosionRadius(cfg.atInt(cfg.creeperBlastRadius, band));
		}
	}

	public static double skeletonLeadFactor(int band) {
		return active(band) ? CairnConfig.get().at(CairnConfig.get().skeletonLeadFactor, band) : 0.0;
	}
}
