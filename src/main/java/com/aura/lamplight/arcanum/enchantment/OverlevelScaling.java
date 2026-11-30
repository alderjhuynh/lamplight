package com.aura.lamplight.arcanum.enchantment;

public final class OverlevelScaling {
    private OverlevelScaling() {}

    public static float extraFor(int levelsOverMax) {
        if (levelsOverMax <= 0) return 0.0F;
        int idx = Math.min(levelsOverMax, ResonanceTuning.OVERLEVEL_HARD_CAP);
        return ResonanceTuning.OVERLEVEL_EFFECT_EXTRA[idx];
    }

    public static float effectiveLevel(int rawLevel, int maxLevel) {
        if (rawLevel <= maxLevel) return rawLevel;
        return maxLevel + extraFor(rawLevel - maxLevel);
    }

    public static int effectiveLevelFloor(int rawLevel, int maxLevel) {
        return (int) Math.floor(effectiveLevel(rawLevel, maxLevel));
    }
}
