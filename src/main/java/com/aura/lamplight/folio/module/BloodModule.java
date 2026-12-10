package com.aura.lamplight.folio.module;

import com.aura.lamplight.folio.spell.BloodSpells;

public final class BloodModule {
    private BloodModule() {}

    public static void init() {
        BloodSpells.registerHooks();
    }
}
