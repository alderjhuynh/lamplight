package com.aura.lamplight.folio.fx;

import java.util.ArrayList;
import java.util.List;

public final class LightningArcMesh {
    private LightningArcMesh() {}

    public static final int STRIDE = 9;
    public static final float KIND_MAIN = 1.0F;
    public static final float KIND_FORK = 0.47F;

    private static final double BODY_MITER = 1.7D;
    private static final double HALO_MITER = 1.25D;

    public static final double GLOW_SCALE = 2.8D;

    public static float[] build(
        final LightningArcPath.Arc arc, final double halfWidth, final double widthScale,
        final double[] camera, final float seed01, final float life01
    ) {
        List<float[]> quads = new ArrayList<>();
        boolean halo = widthScale > 1.0D;
        if (!halo) {
            for (LightningArcPath.Strand fork : arc.branches()) {
                strand(quads, fork, halfWidth * 0.5D, halfWidth, 1.0D, camera, seed01, life01, true, BODY_MITER);
            }
        }
        LightningArcPath.Strand main = halo ? smooth(envelope(arc.main()), 2) : arc.main();
        strand(quads, main, halfWidth * widthScale, halfWidth, widthScale, camera, seed01, life01, false,
            halo ? HALO_MITER : BODY_MITER);
        int total = 0;
        for (float[] q : quads) {
            total += q.length;
        }
        float[] out = new float[total];
        int at = 0;
        for (float[] q : quads) {
            System.arraycopy(q, 0, out, at, q.length);
            at += q.length;
        }
        return out;
    }

    private static void strand(
        final List<float[]> out, final LightningArcPath.Strand strand, final double peakHalfWidth,
        final double bodyHalfWidth, final double widthScale, final double[] camera,
        final float seed01, final float life01, final boolean fork, final double miterLimit
    ) {
        double[][] world = strand.points();
        int n = world.length;
        if (n < 2) {
            return;
        }
        double[][] p = new double[n][3];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 3; k++) {
                p[i][k] = world[i][k] - camera[k];
            }
        }

        double[][] segSide = new double[n - 1][];
        double[] segLen = new double[n - 1];
        double[] along = new double[n];
        for (int i = 0; i < n - 1; i++) {
            double[] seg = {p[i + 1][0] - p[i][0], p[i + 1][1] - p[i][1], p[i + 1][2] - p[i][2]};
            double[] mid = {(p[i][0] + p[i + 1][0]) * 0.5D, (p[i][1] + p[i + 1][1]) * 0.5D, (p[i][2] + p[i + 1][2]) * 0.5D};
            segSide[i] = unit(cross(seg, mid), new double[] {0.0D, 1.0D, 0.0D});
            segLen[i] = Math.sqrt(seg[0] * seg[0] + seg[1] * seg[1] + seg[2] * seg[2]);
            along[i + 1] = along[i] + segLen[i];
        }

        double unit = Math.max(1.0E-4D, bodyHalfWidth * widthScale);
        double total = Math.max(1.0E-6D, along[n - 1]);

        double[][] left = new double[n][];
        double[][] right = new double[n][];
        for (int i = 0; i < n; i++) {
            double[] side;
            double miter = 1.0D;
            if (i == 0) {
                side = segSide[0];
            } else if (i == n - 1) {
                side = segSide[n - 2];
            } else {
                double[] a = segSide[i - 1];
                double[] b = segSide[i];
                side = unit(new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]}, a);
                miter = Math.min(miterLimit, 1.0D / Math.max(1.0E-3D, dot(side, a)));
            }
            double f = along[i] / total;
            double bell = Math.pow(Math.sin(Math.PI * strand.s()[i]), 0.7D);
            double w = fork
                ? peakHalfWidth * (1.0D - 0.92D * f)
                : peakHalfWidth * (widthScale > 1.0D ? 0.1D + 0.9D * bell : 0.45D + 0.55D * bell);
            double o = w * miter;
            if (i > 0 && i < n - 1 && miter > 1.0001D) {
                double reach = 0.5D * Math.min(segLen[i - 1], segLen[i]) / Math.sqrt(miter * miter - 1.0D);
                o = Math.min(o, Math.max(reach, w * 0.35D));
            }
            left[i] = new double[] {p[i][0] + side[0] * o, p[i][1] + side[1] * o, p[i][2] + side[2] * o};
            right[i] = new double[] {p[i][0] - side[0] * o, p[i][1] - side[1] * o, p[i][2] - side[2] * o};
        }

        float kind = fork ? KIND_FORK : KIND_MAIN;
        for (int i = 0; i < n - 1; i++) {
            float u0 = (float) (along[i] / unit);
            float u1 = (float) (along[i + 1] / unit);
            float s0 = (float) strand.s()[i];
            float s1 = (float) strand.s()[i + 1];
            float[] q = new float[STRIDE * 4];
            put(q, 0, left[i], u0, 1.0F, seed01, life01, s0, kind);
            put(q, 1, right[i], u0, -1.0F, seed01, life01, s0, kind);
            put(q, 2, right[i + 1], u1, -1.0F, seed01, life01, s1, kind);
            put(q, 3, left[i + 1], u1, 1.0F, seed01, life01, s1, kind);
            out.add(q);
        }
    }

    private static void put(
        final float[] q, final int vertex, final double[] pos, final float u, final float v,
        final float seed, final float life, final float s, final float kind
    ) {
        int o = vertex * STRIDE;
        q[o] = (float) pos[0];
        q[o + 1] = (float) pos[1];
        q[o + 2] = (float) pos[2];
        q[o + 3] = u;
        q[o + 4] = v;
        q[o + 5] = seed;
        q[o + 6] = life;
        q[o + 7] = s;
        q[o + 8] = kind;
    }


    static LightningArcPath.Strand envelope(final LightningArcPath.Strand in) {
        int n = in.points().length;
        int step = Math.max(1, (n - 1) / 8);
        List<double[]> pts = new ArrayList<>();
        List<Double> s = new ArrayList<>();
        for (int i = 0; i < n - 1; i += step) {
            pts.add(in.points()[i]);
            s.add(in.s()[i]);
        }
        pts.add(in.points()[n - 1]);
        s.add(in.s()[n - 1]);
        double[] sa = new double[s.size()];
        for (int i = 0; i < sa.length; i++) {
            sa[i] = s.get(i);
        }
        return new LightningArcPath.Strand(pts.toArray(new double[0][]), sa, in.branch());
    }

    static LightningArcPath.Strand smooth(final LightningArcPath.Strand in, final int passes) {
        double[][] pts = in.points();
        double[] s = in.s();
        for (int pass = 0; pass < passes; pass++) {
            int n = pts.length;
            double[][] np = new double[2 * (n - 1) + 2][];
            double[] ns = new double[np.length];
            int k = 0;
            np[k] = pts[0];
            ns[k++] = s[0];
            for (int i = 0; i < n - 1; i++) {
                np[k] = lerp(pts[i], pts[i + 1], 0.25D);
                ns[k++] = s[i] + (s[i + 1] - s[i]) * 0.25D;
                np[k] = lerp(pts[i], pts[i + 1], 0.75D);
                ns[k++] = s[i] + (s[i + 1] - s[i]) * 0.75D;
            }
            np[k] = pts[n - 1];
            ns[k] = s[n - 1];
            pts = np;
            s = ns;
        }
        return new LightningArcPath.Strand(pts, s, in.branch());
    }

    private static double[] lerp(final double[] a, final double[] b, final double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    private static double[] cross(final double[] a, final double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(final double[] a, final double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] unit(final double[] v, final double[] fallback) {
        double l = Math.sqrt(dot(v, v));
        return l < 1.0E-9D ? fallback : new double[] {v[0] / l, v[1] / l, v[2] / l};
    }
}
