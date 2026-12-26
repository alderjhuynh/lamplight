package com.aura.lamplight.folio.client.claws;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;

public final class ClawRenderer {
    private ClawRenderer() {}

    private static final float PIXEL = 1.0F / 16.0F;

    public static void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords,
                              final boolean slim, final boolean right, final float grow) {
        float[] mesh = ClawMesh.get(slim, right);
        int block = (lightCoords >> 4) & 15;
        int sky = (lightCoords >> 20) & 15;
        float ambient = 0.3F + 0.7F * Math.max(block, sky * 0.9F) / 15.0F;

        collector.submitCustomGeometry(poseStack, ClawRenderTypes.THORN, (pose, vc) -> emit(vc, pose, mesh, ambient, grow));
    }

    private static void emit(final VertexConsumer vc, final PoseStack.Pose pose, final float[] mesh,
                             final float ambient, final float grow) {
        for (int i = 0; i < mesh.length; i += ClawMesh.STRIDE) {
            float facing = Math.max(0.0F, 0.3F * mesh[i + 7] - 0.75F * mesh[i + 8] - 0.55F * mesh[i + 9]);
            float light = ambient * (0.72F + 0.36F * facing);
            int color = (byte01(mesh[i + 6]) << 24) | (byte01(mesh[i + 5]) << 16) | (byte01(grow) << 8) | byte01(light);
            vc.addVertex(pose, mesh[i] * PIXEL, mesh[i + 1] * PIXEL, mesh[i + 2] * PIXEL)
                .setUv(mesh[i + 3], mesh[i + 4])
                .setColor(color);
        }
    }

    private static int byte01(final float v) {
        return Mth.clamp((int) (v * 255.0F + 0.5F), 0, 255);
    }
}
