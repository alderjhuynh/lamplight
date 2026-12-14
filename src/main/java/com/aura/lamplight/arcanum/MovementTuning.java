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

    public static final int WALLRUN_GRIP_TICKS = 60;
    public static final double WALLRUN_SPEED = 0.32D;
    public static final double WALLRUN_MAX_SPEED = 0.45D;
    public static final double WALLRUN_MIN_ENTRY_SPEED = 0.10D;
    public static final double WALLRUN_MAX_CLIMB = 0.12D;
    public static final double WALLRUN_MAX_HEIGHT_GAIN = 3.0D;
    public static final double WALLRUN_SINK = 0.03D;
    public static final int WALLRUN_REATTACH_TICKS = 10;
    public static final int WALLRUN_GRACE_TICKS = 3;
    public static final int WALLRUN_KEEPALIVE_TIMEOUT_TICKS = 6;
    public static final double WALLRUN_SERVER_WALL_REACH = 0.45D;

    public static final double SKIM_START_SPEED_CURRENT_1 = 0.30D;
    public static final double SKIM_START_SPEED_CURRENT_2 = 0.40D;
    public static final double SKIM_SPEED_CURRENT_1 = 0.72D;
    public static final double SKIM_SPEED_CURRENT_2 = 0.88D;
    public static final double SKIM_ACCEL_CURRENT_1 = 0.008D;
    public static final double SKIM_ACCEL_CURRENT_2 = 0.010D;
    public static final int SKIM_PUMP_TICKS = 8;
    public static final int SKIM_PUMP_COOLDOWN_TICKS = 30;
    public static final double SKIM_DECAY = 0.997D;
    public static final double SKIM_MIN_SPEED = 0.14D;
    public static final double SKIM_ENTRY_REACH = 1.5D;
    public static final double SKIM_DIVE_IMPULSE_MIN = 0.30D;
    public static final double SKIM_DIVE_IMPULSE_MAX = 1.10D;
    public static final int SKIM_GRACE_TICKS = 3;
    public static final int SKIM_KEEPALIVE_TIMEOUT_TICKS = 6;
}
