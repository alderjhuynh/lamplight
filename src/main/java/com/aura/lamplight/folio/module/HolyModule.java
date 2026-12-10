package com.aura.lamplight.folio.module;

import com.aura.lamplight.folio.spell.HolySpells;

public final class HolyModule {
    private HolyModule() {}

    public static void init() {
        HolySpells.registerHooks();
    }
}
