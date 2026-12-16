package com.aura.lamplight.folio.client.rift;

import com.aura.lamplight.apostasy.cataclysm.CataclysmAttributes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class RiftGeometry {
    private RiftGeometry() {}

    private static final int RING_SEGMENTS = 64;
    private static final float DISK_INNER = 1.3F;
    private static final float DISK_OUTER = 4.6F;
    private static final float GLOW_OUTER = 7.5F;
    private static final float DISK_TILT = (float) Math.toRadians(78.0);
    private static final float DISK_ROLL = 0.35F;
    private static final float HULL_SCALE = 1.1F;
    private static final float TUMBLE_A = 0.024F;
    private static final float TUMBLE_B = 0.0162F;

    private static Matrix4f facing(final Vec3 fromCamera) {
        Vector3f d = new Vector3f((float) fromCamera.x, (float) fromCamera.y, (float) fromCamera.z);
        if (d.lengthSquared() < 1.0E-6F) {
            d.set(0.0F, 0.0F, 1.0F);
        }
        d.normalize();
        Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(d);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize();
        Vector3f up = new Vector3f(d).cross(right).normalize();
        return new Matrix4f(
            right.x, right.y, right.z, 0.0F,
            up.x, up.y, up.z, 0.0F,
            d.x, d.y, d.z, 0.0F,
            0.0F, 0.0F, 0.0F, 1.0F);
    }

    static void rift(final PoseStack pose, final SubmitNodeCollector collector, final Vec3 fromCamera,
                     final float size, final float intensity, final float time) {
        pose.pushPose();
        pose.mulPose(facing(fromCamera));
        pose.scale(size, size, size);
        cube(pose, collector, time);

        int tint = argb(CataclysmAttributes.SIGNATURE, intensity);
        collector.order(3).submitCustomGeometry(pose, RiftRenderTypes.GLOW,
            (p, vc) -> ring(vc, p, 0.0F, GLOW_OUTER, 0.0F, 0.0F, tint));
        collector.order(4).submitCustomGeometry(pose, RiftRenderTypes.DISK,
            (p, vc) -> ring(vc, p, DISK_INNER, DISK_OUTER, DISK_TILT, DISK_ROLL, tint));
        pose.popPose();
    }

    private static void cube(final PoseStack pose, final SubmitNodeCollector collector, final float time) {
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(time * TUMBLE_A).rotateX(time * TUMBLE_B));
        collector.order(1).submitCustomGeometry(pose, RiftRenderTypes.SOLID,
            (p, vc) -> box(vc, p, 1.0F, false, 0xFF000000));
        collector.order(2).submitCustomGeometry(pose, RiftRenderTypes.SOLID,
            (p, vc) -> box(vc, p, HULL_SCALE, true, 0xFFFFFFFF));
        pose.popPose();
    }

    private static int argb(final int rgb, final float alpha) {
        return (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static void box(final VertexConsumer vc, final PoseStack.Pose pose,
                            final float half, final boolean inverted, final int color) {
        float[][] normals = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (float[] n : normals) {
            Vector3f normal = new Vector3f(n[0], n[1], n[2]);
            Vector3f u = Math.abs(n[1]) > 0.5F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f v = new Vector3f(normal).cross(u);
            u = new Vector3f(v).cross(normal);
            for (int i = 0; i < 4; i++) {
                float[] c = corners[inverted ? 3 - i : i];
                Vector3f p = new Vector3f(normal).add(new Vector3f(u).mul(c[0])).add(new Vector3f(v).mul(c[1])).mul(half);
                vc.addVertex(pose, p.x, p.y, p.z).setColor(color);
            }
        }
    }

    private static void ring(final VertexConsumer vc, final PoseStack.Pose pose, final float inner, final float outer,
                             final float tilt, final float roll, final int color) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / RING_SEGMENTS;
            float a1 = Mth.TWO_PI * (i + 1) / RING_SEGMENTS;
            ringVertex(vc, pose, inner, 0.0F, a0, tilt, roll, color);
            ringVertex(vc, pose, outer, 1.0F, a0, tilt, roll, color);
            ringVertex(vc, pose, outer, 1.0F, a1, tilt, roll, color);
            ringVertex(vc, pose, inner, 0.0F, a1, tilt, roll, color);
        }
    }

    private static void ringVertex(final VertexConsumer vc, final PoseStack.Pose pose, final float radius, final float u,
                                   final float angle, final float tilt, final float roll, final int color) {
        float x = radius * (float) Math.cos(angle);
        float y = radius * (float) Math.sin(angle) * (float) Math.cos(tilt);
        float z = radius * (float) Math.sin(angle) * (float) Math.sin(tilt);
        float rx = x * (float) Math.cos(roll) - y * (float) Math.sin(roll);
        float ry = x * (float) Math.sin(roll) + y * (float) Math.cos(roll);
        vc.addVertex(pose, rx, ry, z).setUv(u, angle / Mth.TWO_PI).setColor(color);
    }
}
