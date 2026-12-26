package com.aura.lamplight.folio.module;

import com.aura.lamplight.folio.spell.WindSpells;

public final class WindModule {
    private WindModule() {}

    public static void init() {
        WindSpells.registerHooks();
        com.aura.lamplight.folio.slipstream.SlipstreamHandler.initialize();
    }
}
