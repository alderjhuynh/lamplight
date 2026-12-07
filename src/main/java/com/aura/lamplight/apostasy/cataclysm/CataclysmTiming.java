package com.aura.lamplight.apostasy.cataclysm;

public final class CataclysmTiming {
	private CataclysmTiming() {
	}

	public static final int TRIGGER_GRACE_TICKS = 60;

	public static final int SUN_BLAST_TICKS = 100;
	public static final int SUN_FADE_DELAY_TICKS = 30;
	public static final int SUN_FADE_TICKS = 160;

	public static final int RIFT_DELAY_AFTER_SUN_TICKS = 20 * 60;
	public static final int RIFT_OPEN_TICKS = 200;
	public static final long RIFT_GROWTH_TICKS = 24000L * 10L;

	public static final float RIFT_MIN_HALF_ANGLE_DEG = 0.9F;
	public static final float RIFT_MAX_HALF_ANGLE_DEG = 11.0F;
	public static final int RIFT_TREMOR_INTERVAL_TICKS = 20 * 90;

	public static final float DEAD_SUN_SKY_LIGHT_LEVEL = 4.0F;
	public static final float DAYTIME_SPAWN_RATE = 0.5F;
}
