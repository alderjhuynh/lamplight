package com.aura.lamplight.folio.client.fx;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

public final class EntityFxRenderState {
    private EntityFxRenderState() {}

    public static final RenderStateDataKey<Boolean> WHITEOUT = RenderStateDataKey.create();
    public static final RenderStateDataKey<Boolean> QUARRY = RenderStateDataKey.create();
    /** Set only on the local player's own state while they are veiled. */
    public static final RenderStateDataKey<Boolean> SELF_VEILED = RenderStateDataKey.create();
}
