package com.aura.lamplight.journeyman.combat;

import com.aura.lamplight.mixin.arcanum.ArrowBaseDamageAccessor;
import com.aura.lamplight.mixin.journeyman.ArrowPierceInvoker;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

public final class ArrowTweaks {
	private ArrowTweaks() {
	}

	public static double baseDamage(final AbstractArrow arrow) {
		return ((ArrowBaseDamageAccessor) arrow).arsenal$getBaseDamage();
	}

	public static void addPierce(final AbstractArrow arrow, final int extra) {
		int level = Math.min(127, arrow.getPierceLevel() + extra);
		((ArrowPierceInvoker) arrow).lamplight$setPierceLevel((byte) level);
	}
}
