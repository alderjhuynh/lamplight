package com.aura.lamplight.folio.spell;

public record TargetProfile(Mode mode, double range, double coneDot, double coneReach) {

    public enum Mode {
        HARM,
        HELP
    }

    public static TargetProfile harm(final double range) {
        return new TargetProfile(Mode.HARM, range, 0.0D, 0.0D);
    }

    public static TargetProfile help(final double range) {
        return new TargetProfile(Mode.HELP, range, 0.0D, 0.0D);
    }

    public TargetProfile withCone(final double dot, final double reach) {
        return new TargetProfile(mode, range, dot, reach);
    }

    public boolean hasCone() {
        return coneDot > 0.0D && coneReach > 0.0D;
    }
}
