package com.aura.lamplight.folio.client.wind;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class WindMesh {

    private record Vertex(float x, float y, float z, float u, float v, int color) {}

    private final Vec3 camera;
    private final Vec3 origin;
    private final float density;
    private final List<Vertex> vertices = new ArrayList<>();

    WindMesh(final Vec3 camera) {
        this(camera, camera, 1.0F);
    }

    WindMesh(final Vec3 camera, final Vec3 origin, final float density) {
        this.camera = camera;
        this.origin = origin;
        this.density = density;
    }

    boolean isEmpty() {
        return vertices.isEmpty();
    }

    void ribbon(
        final List<Vec3> points, final double halfWidth, final boolean taper,
        final float seed, final float dissolve, final boolean solid
    ) {
        if (points.size() < 2 || dissolve >= 1.0F) {
            return;
        }
        int color = 0xFF000000
            | (Mth.clamp((int) (seed * 255.0F), 0, 255) << 16)
            | (Mth.clamp((int) (dissolve * 255.0F), 0, 255) << 8)
            | (solid ? 255 : 0);
        Vec3 previousLeft = null;
        Vec3 previousRight = null;
        float previousU = 0.0F;
        float length = 0.0F;
        for (int i = 0; i < points.size(); i++) {
            Vec3 at = points.get(i);
            if (i > 0) {
                length += (float) at.distanceTo(points.get(i - 1)) * density;
            }
            Vec3 tangent = points.get(Math.min(i + 1, points.size() - 1)).subtract(points.get(Math.max(i - 1, 0)));
            Vec3 side = tangent.cross(camera.subtract(at));
            side = side.lengthSqr() < 1.0E-10D ? Vec3.ZERO : side.normalize();
            double width = halfWidth;
            if (taper) {
                width *= 0.15D + 0.85D * Math.sin(Math.PI * i / (points.size() - 1.0D));
            }
            Vec3 left = at.add(side.scale(width));
            Vec3 right = at.subtract(side.scale(width));
            if (previousLeft != null) {
                add(previousLeft, previousU, -1.0F, color);
                add(previousRight, previousU, 1.0F, color);
                add(right, length, 1.0F, color);
                add(left, length, -1.0F, color);
            }
            previousLeft = left;
            previousRight = right;
            previousU = length;
        }
    }

    void line(final Vec3 from, final Vec3 to, final double halfWidth, final float seed, final boolean solid) {
        ribbon(List.of(from, to), halfWidth, false, seed, 0.0F, solid);
    }

    void arc(
        final Vec3 center, final Vec3 axis, final double radius, final double startAngle, final double sweep,
        final double halfWidth, final float seed, final float dissolve
    ) {
        Vec3 forward = axis.normalize();
        Vec3 a = Math.abs(forward.y) > 0.99D ? new Vec3(1.0D, 0.0D, 0.0D) : forward.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        Vec3 b = forward.cross(a);
        int steps = Math.max(4, (int) (Math.abs(sweep) * 4.0D));
        List<Vec3> points = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            double angle = startAngle + sweep * i / steps;
            points.add(center.add(a.scale(Math.cos(angle) * radius)).add(b.scale(Math.sin(angle) * radius)));
        }
        ribbon(points, halfWidth, Math.abs(sweep) < Math.PI * 1.99D, seed, dissolve, false);
    }

    private void add(final Vec3 at, final float u, final float v, final int color) {
        vertices.add(new Vertex((float) (at.x - origin.x), (float) (at.y - origin.y), (float) (at.z - origin.z), u, v, color));
    }

    void emit(final PoseStack.Pose pose, final VertexConsumer consumer) {
        for (Vertex v : vertices) {
            consumer.addVertex(pose, v.x, v.y, v.z).setUv(v.u, v.v).setColor(v.color);
        }
    }
}
