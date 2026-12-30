package com.aura.lamplight.arcanum.enchantment;

public final class MeasureModel {
    private MeasureModel() {}

    public static final int MAX_STACKS = 5;
    public static final int TIMEOUT_TICKS = 120;
    private static final float MAX_REDUCTION = 0.5F;

    public record State<T>(T target, int stacks, long lastHit) {
        public boolean expired(long now) {
            return now - lastHit > TIMEOUT_TICKS;
        }
    }

    public static <T> State<T> hit(State<T> state, T target, long now, boolean charged) {
        boolean live = state != null && !state.expired(now);
        if (live && state.target() != target) {
            if (now == state.lastHit()) return state;
            live = false;
        }
        int stacks = live ? state.stacks() : 0;
        if (charged) stacks = Math.min(MAX_STACKS, stacks + 1);
        return new State<>(target, stacks, now);
    }

    public static <T> float damageMultiplier(State<T> state, T attacker, long now, int level) {
        if (level <= 0 || state == null || state.expired(now) || state.target() != attacker) return 1.0F;
        float perStack = 0.02F + 0.01F * level;
        return 1.0F - Math.min(MAX_REDUCTION, perStack * state.stacks());
    }
}
