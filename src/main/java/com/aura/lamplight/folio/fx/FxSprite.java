package com.aura.lamplight.folio.fx;

public enum FxSprite {
    GLOW_SOFT,
    GLOW_CORE,
    SPARKLE,
    STAR6,
    RING_THIN,
    RING_SOFT,
    RING_RUNIC,
    GLYPH_ARCANE,
    GLYPH_HOLY,
    GLYPH_NATURE,
    BEAM_SOFT,
    BEAM_BOLT,
    SHARD_ICE,
    SNOWFLAKE,
    THORN,
    LEAF,
    DROP,
    FEATHER,
    SWIRL,
    SLASH,
    CROSS_HOLY,
    SMOKE,
    STONE_CHIP,
    RUNE_A,
    RUNE_B,
    VORTEX,
    DOT,
    SPLASH;

    public static FxSprite byOrdinal(final int ordinal) {
        FxSprite[] all = values();
        return all[Math.floorMod(ordinal, all.length)];
    }
}
