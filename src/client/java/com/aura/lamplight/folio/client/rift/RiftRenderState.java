package com.aura.lamplight.folio.client.rift;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

public class RiftRenderState extends EntityRenderState {
    Vec3 offset = Vec3.ZERO;
    float size;
    float intensity;
}
