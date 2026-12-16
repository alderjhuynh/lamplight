package com.aura.lamplight.folio.client.rift;

import com.aura.lamplight.folio.entity.ModEntityTypes;
import net.minecraft.client.renderer.entity.EntityRenderers;

public final class RiftClient {
    private RiftClient() {}

    public static void init() {
        RiftRenderTypes.init();
        EntityRenderers.register(ModEntityTypes.RIFT, RiftEntityRenderer::new);
    }
}
