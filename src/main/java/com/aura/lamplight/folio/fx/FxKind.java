package com.aura.lamplight.folio.fx;

public enum FxKind {
    BILLBOARD,
    STREAK,
    RING,
    BEAM,
    GLYPH,
    FLASH,
    TUMBLE,
    PUFF,
    SLASH,
    WIND,
    SPIRAL;

    public static FxKind byOrdinal(final int ordinal) {
        FxKind[] all = values();
        return all[Math.floorMod(ordinal, all.length)];
    }
}
