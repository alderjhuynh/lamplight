package com.aura.lamplight.folio.client.module;

public final class FolioClientModules {
    private FolioClientModules() {}

    public static void init() {
        IceClientModule.init();
        LightningClientModule.init();
        ArcaneClientModule.init();
        FlameClientModule.init();
        WindClientModule.init();
        HolyClientModule.init();
        BloodClientModule.init();
    }
}
