package com.aura.lamplight.folio.module;

public final class FolioModules {
    private FolioModules() {}

    public static void init() {
        IceModule.init();
        LightningModule.init();
        ArcaneModule.init();
        FlameModule.init();
        WindModule.init();
        HolyModule.init();
        BloodModule.init();
    }
}
