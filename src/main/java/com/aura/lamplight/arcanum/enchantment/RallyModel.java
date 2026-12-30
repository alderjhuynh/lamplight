package com.aura.lamplight.arcanum.enchantment;

public final class RallyModel {
    private RallyModel() {}

    public static final int DECAY_TICKS = 200;
    public static final int COOLDOWN_TICKS = 300;

    public record State(float charge, long lastBlock, long readyAt) {}

    public record Result(State state, boolean rallied) {}

    public static float threshold(int level) {
        return Math.max(12.0F, 36.0F - 6.0F * level);
    }

    public static Result block(State state, float blocked, long now, int level) {
        if (state != null && now < state.readyAt()) return new Result(state, false);
        float charge = state != null && now - state.lastBlock() <= DECAY_TICKS ? state.charge() : 0.0F;
        charge += Math.max(0.0F, blocked);
        if (charge >= threshold(level)) return new Result(new State(0.0F, now, now + COOLDOWN_TICKS), true);
        return new Result(new State(charge, now, 0L), false);
    }
}
