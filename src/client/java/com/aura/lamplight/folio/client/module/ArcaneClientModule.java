package com.aura.lamplight.folio.client.module;

public final class ArcaneClientModule {
    private ArcaneClientModule() {}

    public static void init() {
        com.aura.lamplight.folio.client.rift.RiftClient.init();
    }
}
