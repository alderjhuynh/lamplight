package com.aura.lamplight.arcanum.enchantment;

public final class ResonanceTuning {
    private ResonanceTuning() {}

    public static final int DENSE_SHELF_POTENCY = 2;
    public static final int ENCHANTED_SHELF_POTENCY = 1;
    public static final int REGULAR_SHELF_POTENCY = 1;
    public static final int POTENCY_CAP = 30;

    public static final int DEDICATED_MIN_COPIES = 2;

    public static final double LOCKED_INCLUSION_PER_COPY = 0.06;
    public static final double LOCKED_INCLUSION_CAP = 0.90;

    public static final int DISCIPLINE_SLOT_COUNT = 6;
    public static final double DISCIPLINE_PRUNE_PER_SHELF = 0.18;
    public static final double DISCIPLINE_PRUNE_CAP = 0.75;

    public static final double CAPSTONE_INJECT_PER_SHELF = 0.10;
    public static final double CAPSTONE_INJECT_CAP = 0.45;
    public static final int CAPSTONE_SLOT = 2;

    public static final double[] OVERLEVEL_PLUS1_BY_SHELVES = {0.00, 0.00, 0.12, 0.24, 0.36};
    public static final double[] OVERLEVEL_PLUS2_BY_SHELVES = {0.00, 0.00, 0.00, 0.04, 0.09};
    public static final int OVERLEVEL_HARD_CAP = 2;
    public static final float[] OVERLEVEL_EFFECT_EXTRA = {0.0F, 0.50F, 0.75F};
    public static final int OVERLEVEL_PRICE_EXTRA_LEVELS = 1;

    public static final int OFFER_SLOTS = 3;
}
