package com.aura.lamplight.folio.client.claws;

import java.util.ArrayList;
import java.util.List;

public final class ClawMesh {
    private ClawMesh() {}

    public static final int STRIDE = 10;

    private static final float BARK = 0.25F;
    private static final float TALON = 0.75F;

    private static float[] wideRight;
    private static float[] wideLeft;
    private static float[] slimRight;
    private static float[] slimLeft;

    public static float[] get(final boolean slim, final boolean right) {
        if (slim) {
            if (right) {
                return slimRight != null ? slimRight : (slimRight = build(true, true));
            }
            return slimLeft != null ? slimLeft : (slimLeft = build(true, false));
        }
        if (right) {
            return wideRight != null ? wideRight : (wideRight = build(false, true));
        }
        return wideLeft != null ? wideLeft : (wideLeft = build(false, false));
    }

    private static float[] build(final boolean slim, final boolean right) {
        List<float[]> out = new ArrayList<>();
        float width = slim ? 3.0F : 4.0F;
        float centerX = (slim ? -0.5F : -1.0F) * (right ? 1.0F : -1.0F);
        float outer = right ? -1.0F : 1.0F;
        float halfX = width * 0.5F;

        vine(out, centerX, halfX, outer, 0.0F);
        vine(out, centerX, halfX, outer, (float) Math.PI);

        for (int i = 0; i < 3; i++) {
            float x = centerX + (i - 1) * halfX * 0.72F;
            tube(out, new float[][] {
                {x, 7.2F, -2.25F}, {x, 9.0F, -2.6F}, {x, 10.4F, -1.7F}
            }, 0.72F, 0.6F, 0.42F, 0.56F, BARK);
        }

        for (int i = 0; i < 3; i++) {
            float spread = i - 1;
            float x = centerX + spread * halfX * 0.72F;
            float length = i == 1 ? 1.12F : 1.0F;
            float[][] talon = {
                {x, 9.4F, -1.8F},
                {x + spread * 0.45F, 12.2F * length, -2.5F},
                {x + spread * 0.95F, 15.0F * length, -2.0F},
                {x + spread * 1.2F, 17.0F * length, -0.6F},
                {x + spread * 1.25F, 18.0F * length, 1.4F}
            };
            tube(out, talon, 0.78F, 0.04F, 0.55F, 1.0F, TALON);
            spur(out, talon[1], spread * 0.6F, 0.2F, -1.0F, 1.7F, 0.66F);
            spur(out, talon[2], outer * 0.8F, 0.1F, -0.7F, 1.2F, 0.8F);
        }

        float inner = centerX - outer * halfX;
        tube(out, new float[][] {
            {inner, 7.8F, -0.6F},
            {inner - outer * 1.5F, 10.0F, -1.2F},
            {inner - outer * 1.9F, 12.2F, -0.6F},
            {inner - outer * 1.3F, 13.6F, 0.9F}
        }, 0.66F, 0.04F, 0.6F, 1.0F, TALON);

        float[] flat = new float[out.size() * STRIDE];
        for (int i = 0; i < out.size(); i++) {
            System.arraycopy(out.get(i), 0, flat, i * STRIDE, STRIDE);
        }
        return flat;
    }

    private static void vine(final List<float[]> out, final float centerX, final float halfX, final float outer, final float phase) {
        int points = 26;
        float[][] path = new float[points][];
        for (int i = 0; i < points; i++) {
            float t = i / (points - 1.0F);
            double angle = phase + outer * t * Math.PI * 3.0D;
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            double squash = Math.pow(Math.pow(Math.abs(c), 4.0D) + Math.pow(Math.abs(s), 4.0D), 0.25D);
            path[i] = new float[] {
                centerX + (float) (c / squash) * (halfX + 0.42F),
                1.6F + t * 7.6F,
                (float) (s / squash) * 2.42F
            };
        }
        tube(out, path, 0.34F, 0.46F, 0.0F, 0.5F, BARK);
        for (int i = 2; i < points - 1; i += 4) {
            float[] p = path[i];
            spur(out, p, p[0] - centerX, i % 8 == 2 ? -0.9F : 0.9F, p[2], 1.35F, 0.5F * i / points);
        }
    }

    private static void spur(final List<float[]> out, final float[] base, final float dx, final float dy, final float dz,
                             final float length, final float growth) {
        float[] d = normalize(dx, dy, dz);
        tube(out, new float[][] {
            base,
            {base[0] + d[0] * length, base[1] + d[1] * length, base[2] + d[2] * length}
        }, 0.34F, 0.02F, growth, Math.min(1.0F, growth + 0.1F), TALON);
    }

    private static void tube(final List<float[]> out, final float[][] path, final float from, final float to,
                             final float growFrom, final float growTo, final float kind) {
        int n = path.length;
        float[][][] rings = new float[n][4][];
        float[] along = new float[n];
        float[] side = null;
        for (int i = 0; i < n; i++) {
            float[] a = path[Math.max(0, i - 1)];
            float[] b = path[Math.min(n - 1, i + 1)];
            float[] tangent = normalize(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
            float[] hint = side != null ? side : Math.abs(tangent[0]) < 0.9F ? new float[] {1, 0, 0} : new float[] {0, 0, 1};
            float dot = hint[0] * tangent[0] + hint[1] * tangent[1] + hint[2] * tangent[2];
            side = normalize(hint[0] - tangent[0] * dot, hint[1] - tangent[1] * dot, hint[2] - tangent[2] * dot);
            float[] other = cross(tangent, side);
            float radius = from + (to - from) * (i / (n - 1.0F));
            for (int k = 0; k < 4; k++) {
                double angle = k * Math.PI * 0.5D + Math.PI * 0.25D;
                float c = (float) Math.cos(angle) * radius * 1.3F;
                float s = (float) Math.sin(angle) * radius * 1.3F;
                rings[i][k] = new float[] {
                    path[i][0] + side[0] * c + other[0] * s,
                    path[i][1] + side[1] * c + other[1] * s,
                    path[i][2] + side[2] * c + other[2] * s
                };
            }
            if (i > 0) {
                float[] p = path[i - 1];
                float x = path[i][0] - p[0];
                float y = path[i][1] - p[1];
                float z = path[i][2] - p[2];
                along[i] = along[i - 1] + (float) Math.sqrt(x * x + y * y + z * z);
            }
        }
        for (int i = 0; i < n - 1; i++) {
            float g0 = growFrom + (growTo - growFrom) * (i / (n - 1.0F));
            float g1 = growFrom + (growTo - growFrom) * ((i + 1) / (n - 1.0F));
            float u0 = kind == TALON ? along[i] / along[n - 1] : along[i];
            float u1 = kind == TALON ? along[i + 1] / along[n - 1] : along[i + 1];
            for (int k = 0; k < 4; k++) {
                float[] a = rings[i][k];
                float[] b = rings[i][(k + 1) % 4];
                float[] c = rings[i + 1][(k + 1) % 4];
                float[] d = rings[i + 1][k];
                float[] normal = normalize(
                    a[0] + b[0] + c[0] + d[0] - 2.0F * (path[i][0] + path[i + 1][0]),
                    a[1] + b[1] + c[1] + d[1] - 2.0F * (path[i][1] + path[i + 1][1]),
                    a[2] + b[2] + c[2] + d[2] - 2.0F * (path[i][2] + path[i + 1][2]));
                vertex(out, a, u0, 0.0F, g0, kind, normal);
                vertex(out, b, u0, 1.0F, g0, kind, normal);
                vertex(out, c, u1, 1.0F, g1, kind, normal);
                vertex(out, d, u1, 0.0F, g1, kind, normal);
            }
        }
    }

    private static void vertex(final List<float[]> out, final float[] p, final float along, final float around,
                               final float growth, final float kind, final float[] n) {
        out.add(new float[] {p[0], p[1], p[2], along, around, growth, kind, n[0], n[1], n[2]});
    }

    private static float[] normalize(final float x, final float y, final float z) {
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        return length < 1.0E-5F ? new float[] {0, 1, 0} : new float[] {x / length, y / length, z / length};
    }

    private static float[] cross(final float[] a, final float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
