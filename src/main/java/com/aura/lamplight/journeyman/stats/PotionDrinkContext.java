package com.aura.lamplight.journeyman.stats;

import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

public final class PotionDrinkContext {
	private static final ThreadLocal<LivingEntity> DRINKER = new ThreadLocal<>();

	private PotionDrinkContext() {
	}

	public static void begin(final LivingEntity entity) {
		DRINKER.set(entity);
	}

	public static void end() {
		DRINKER.remove();
	}

	public static boolean isDrinking(final @Nullable LivingEntity entity) {
		return entity != null && DRINKER.get() == entity;
	}
}
