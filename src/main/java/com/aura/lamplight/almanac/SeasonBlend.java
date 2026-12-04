package com.aura.lamplight.almanac;

public record SeasonBlend(Season from, Season to, float t) {

    public static SeasonBlend ofPhase(final float phase) {
        final float q = phase - 0.5f;
        final int lower = (int) Math.floor(q);
        final float t = q - lower;
        return new SeasonBlend(
                Season.VALUES[Math.floorMod(lower, 4)],
                Season.VALUES[Math.floorMod(lower + 1, 4)],
                t);
    }

    public float weight(final Season season) {
        float weight = 0.0f;
        if (from == season) {
            weight += 1.0f - t;
        }
        if (to == season) {
            weight += t;
        }
        return weight;
    }

    public float lerp(final float[] bySeason) {
        final float a = bySeason[from.ordinal()];
        final float b = bySeason[to.ordinal()];
        return a + (b - a) * t;
    }
}
