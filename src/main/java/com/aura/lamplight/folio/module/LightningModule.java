package com.aura.lamplight.folio.module;

import com.aura.lamplight.folio.spell.LightningSpells;

public final class LightningModule {
    private LightningModule() {}

    public static void init() {
        LightningSpells.registerHooks();
    }
}
