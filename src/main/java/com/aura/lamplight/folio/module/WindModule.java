package com.aura.lamplight.folio.module;

import com.aura.lamplight.folio.spell.WindSpells;

public final class WindModule {
    private WindModule() {}

    public static void init() {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay()
            .register(com.aura.lamplight.folio.GaleWheelPayload.TYPE, com.aura.lamplight.folio.GaleWheelPayload.STREAM_CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay()
            .register(com.aura.lamplight.folio.GalefistPayload.TYPE, com.aura.lamplight.folio.GalefistPayload.STREAM_CODEC);
        WindSpells.registerHooks();
        com.aura.lamplight.folio.spell.GaleWheelSpell.registerHooks();
        com.aura.lamplight.folio.slipstream.SlipstreamHandler.initialize();
    }
}
