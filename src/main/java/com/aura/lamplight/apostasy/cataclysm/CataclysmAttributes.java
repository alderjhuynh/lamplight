package com.aura.lamplight.apostasy.cataclysm;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;

public final class CataclysmAttributes {
	public static final int SIGNATURE = 0xFFD1B9EB;

	private static final int DEAD_SKY = 0xFF2E2934;
	private static final int DEAD_FOG = 0xFF3A3342;
	private static final int DEAD_CLOUD_RGB = 0x4A4358;
	private static final int DEAD_SKY_LIGHT_COLOR = 0xFFA99BC4;
	private static final float DEAD_SKY_LIGHT_FACTOR = 0.55F;
	private static final float DEAD_DAY_STARS = 0.6F;

	private CataclysmAttributes() {
	}

	public static void addLayers(EnvironmentAttributeSystem.Builder builder, Level level) {
		if (!Cataclysm.affects(level)) {
			return;
		}

		builder.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_LEVEL, (value, tick) -> {
			float dead = Cataclysm.sunDeath(level);
			return dead <= 0.0F ? value : Mth.lerp(dead, value, Math.min(value, CataclysmTiming.DEAD_SUN_SKY_LIGHT_LEVEL));
		});
		builder.addTimeBasedLayer(EnvironmentAttributes.MONSTERS_BURN, (value, tick) -> Cataclysm.sunDeath(level) > 0.5F ? Boolean.FALSE : value);

		builder.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (value, tick) -> tint(level, value, DEAD_SKY));
		builder.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (value, tick) -> tint(level, value, DEAD_FOG));
		builder.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_COLOR, (value, tick) -> tint(level, value, DEAD_SKY_LIGHT_COLOR));
		builder.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (value, tick) -> {
			float amount = daylightDeath(level);
			return amount <= 0.0F ? value : ARGB.color(ARGB.alpha(value), ARGB.srgbLerp(amount, value, ARGB.opaque(DEAD_CLOUD_RGB)));
		});
		builder.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (value, tick) -> {
			float amount = daylightDeath(level);
			return amount <= 0.0F ? value : value * Mth.lerp(amount, 1.0F, DEAD_SKY_LIGHT_FACTOR);
		});
		builder.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (value, tick) -> {
			float dead = Cataclysm.sunDeath(level);
			return dead <= 0.0F ? value : ARGB.multiplyAlpha(value, 1.0F - dead);
		});
		builder.addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (value, tick) -> {
			float amount = daylightDeath(level);
			return amount <= 0.0F ? value : Math.max(value, DEAD_DAY_STARS * amount);
		});
	}

	private static float daylightDeath(Level level) {
		float dead = Cataclysm.sunDeath(level);
		return dead <= 0.0F ? 0.0F : dead * Cataclysm.dayFactor(level);
	}

	private static int tint(Level level, int value, int deadColor) {
		float amount = daylightDeath(level);
		return amount <= 0.0F ? value : ARGB.srgbLerp(amount, value, deadColor);
	}
}
