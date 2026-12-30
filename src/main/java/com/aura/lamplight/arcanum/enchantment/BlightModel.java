package com.aura.lamplight.arcanum.enchantment;

public final class BlightModel {
    private BlightModel() {}

    public static final int DURATION_TICKS = 80;
    private static final float MAX_REDUCTION = 0.8F;

    public static float healingMultiplier(int level) {
        if (level <= 0) return 1.0F;
        return 1.0F - Math.min(MAX_REDUCTION, 0.10F + 0.20F * level);
    }
}
