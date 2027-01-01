package com.aura.lamplight.folio.warlock;

public final class WarlockRules {
    private WarlockRules() {}

    public static final int MAX_RANK = 5;
    public static final int SPELL_SLOTS = 2;

    public static final int DEVOTION_PER_POINT = 750;
    public static final int MAX_POINTS = 20;

    public static final double BREAK_PENALTY = 0.25D;

    public static final double DAMAGE_DEVOTION = 1.0D;
    public static final double HEAL_DEVOTION = 1.0D;
    public static final double UTILITY_IN_COMBAT = 2.0D;
    public static final double UTILITY_OUT_OF_COMBAT = 1.0D;
    public static final double TENET_MULTIPLIER = 1.5D;
    public static final double REDUCED_SHARE = 0.25D;
    public static final double PER_TYPE_DAILY_FULL = 200.0D;

    private static final int[] THRESHOLDS = {0, 500, 2000, 6000, 15000};
    private static final double[] POWER = {0.10D, 0.20D, 0.30D, 0.40D, 0.50D};
    private static final double[] COOLDOWN = {0.10D, 0.15D, 0.20D, 0.30D, 0.35D};
    private static final double[] MAX_MANA = {20.0D, 35.0D, 50.0D, 65.0D, 80.0D};
    private static final double[] MANA_REGEN = {0.10D, 0.15D, 0.20D, 0.25D, 0.30D};

    public static int rank(final double devotion) {
        int rank = 1;
        for (int i = 1; i < THRESHOLDS.length; i++) {
            if (devotion >= THRESHOLDS[i]) {
                rank = i + 1;
            }
        }
        return rank;
    }

    public static int nextThreshold(final int rank) {
        return rank >= MAX_RANK ? -1 : THRESHOLDS[Math.max(1, rank)];
    }

    private static int index(final int rank) {
        return Math.max(1, Math.min(MAX_RANK, rank)) - 1;
    }

    public static double power(final int rank) {
        return POWER[index(rank)];
    }

    public static double cooldown(final int rank) {
        return COOLDOWN[index(rank)];
    }

    public static double maxMana(final int rank) {
        return MAX_MANA[index(rank)];
    }

    public static double manaRegen(final int rank) {
        return MANA_REGEN[index(rank)];
    }

    public static int points(final double devotion) {
        return (int) Math.min(MAX_POINTS, Math.floor(Math.max(0.0D, devotion) / DEVOTION_PER_POINT));
    }

    public static double afterBreaking(final double devotion) {
        return Math.max(0.0D, devotion * (1.0D - BREAK_PENALTY));
    }

    public static double fromMob(final double raw, final double earnedToday, final boolean spawned) {
        if (raw <= 0.0D) {
            return 0.0D;
        }
        if (spawned) {
            return raw * REDUCED_SHARE;
        }
        double room = Math.max(0.0D, PER_TYPE_DAILY_FULL - earnedToday);
        double full = Math.min(raw, room);
        return full + (raw - full) * REDUCED_SHARE;
    }

    public static double scaled(final int rank, final double base, final double step) {
        return base + step * index(rank);
    }
}
