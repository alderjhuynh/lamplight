package com.aura.lamplight.folio.client.module;

public final class ArcaneClientModule {
    private ArcaneClientModule() {}

    public static void init() {
        com.aura.lamplight.folio.client.rift.RiftClient.init();
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
            com.aura.lamplight.folio.particle.ModParticles.ARCANE_SLASH,
            com.aura.lamplight.folio.client.ArcaneSlashParticle.Provider::new);
    }
}
