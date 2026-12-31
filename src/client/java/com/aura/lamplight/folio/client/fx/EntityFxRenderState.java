package com.aura.lamplight.folio.client.fx;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

public final class EntityFxRenderState {
    private EntityFxRenderState() {}

    public static final RenderStateDataKey<Boolean> WHITEOUT = RenderStateDataKey.create();
    public static final RenderStateDataKey<Boolean> QUARRY = RenderStateDataKey.create();
    public static final RenderStateDataKey<Boolean> SELF_VEILED = RenderStateDataKey.create();
    public static final RenderStateDataKey<Integer> ENTITY_ID = RenderStateDataKey.create();
}
