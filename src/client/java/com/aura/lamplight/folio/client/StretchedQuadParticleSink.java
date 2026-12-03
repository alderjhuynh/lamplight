package com.aura.lamplight.folio.client;

import net.minecraft.client.particle.SingleQuadParticle;

public interface StretchedQuadParticleSink {

    void lamplight$addStretched(
        SingleQuadParticle.Layer layer,
        float x, float y, float z,
        float qx, float qy, float qz, float qw,
        float halfX, float halfY,
        float u0, float u1, float v0, float v1,
        int color, int lightCoords
    );

    record StretchedQuad(
        float x, float y, float z,
        float qx, float qy, float qz, float qw,
        float halfX, float halfY,
        float u0, float u1, float v0, float v1,
        int color,
        int lightCoords
    ) {}
}
