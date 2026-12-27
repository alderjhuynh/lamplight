package com.aura.lamplight.folio.client.module;

public final class WindClientModule {
    private WindClientModule() {}

    public static void init() {
        com.aura.lamplight.folio.client.wind.SlipstreamClient.init();
        com.aura.lamplight.folio.client.wind.GaleWheelClient.init();
        com.aura.lamplight.folio.client.wind.phantom.PhantomSlashClient.init();
        com.aura.lamplight.folio.client.wind.GalefistClient.init();
    }
}
