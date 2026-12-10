package com.aura.lamplight.folio.spell;

public enum CastPose {
    NONE,
    HOLD,
    PALM,
    SPREAD,
    RAISE,
    SLAM,
    NOVA,
    BLESS,
    SIGIL,
    SLASH,
    CLENCH,
    GUARD,
    FLURRY,
    LAUNCH,
    DIVE;

    public static CastPose byOrdinal(final int ordinal) {
        CastPose[] all = values();
        return all[Math.floorMod(ordinal, all.length)];
    }
}
