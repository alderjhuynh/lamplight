package com.aura.lamplight.folio.module;

import com.aura.lamplight.folio.spell.ArcaneSpells;

public final class ArcaneModule {
    private ArcaneModule() {}

    public static void init() {
        ArcaneSpells.registerHooks();
    }
}
