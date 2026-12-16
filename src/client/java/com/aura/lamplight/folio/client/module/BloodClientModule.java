package com.aura.lamplight.folio.client.module;

public final class BloodClientModule {
    private BloodClientModule() {}

    public static void init() {
        com.aura.lamplight.folio.client.BloodhoundClient.init();
    }
}
