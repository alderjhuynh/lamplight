package com.aura.lamplight.arcanum;

import net.minecraft.resources.Identifier;

public final class MovementTuning {
    private MovementTuning() {}

    public static final double DASH_STRENGTH = 0.6D;

    public static final Identifier BOOST_DRAG_ID = Arcanum.id("enchantment.aerodynamics.boost");
    public static final double BOOST_DRAG_REDUCTION = 0.25D;

    public static final double KNOCKBACK_KEEP = 0.5D;

    public static final int DASH_COOLDOWN_TICKS = 40;
    public static final int DOUBLE_JUMP_MAX_BUDGET = 80;
    public static final int DOUBLE_JUMP_COST = 40;
    public static final int BOOST_DURATION_TICKS = 60;
    public static final int EXTRA_BOOST_TICKS = 40;
    public static final int WAVEDASH_START_WINDOW_TICKS = DASH_COOLDOWN_TICKS / 2 + 5;

    public static final int LATENCY_TOLERANCE_TICKS = 10;
    public static final int DASH_GRACE_TICKS = 12;
    public static final int GLIDE_GRACE_TICKS = 3;
}
