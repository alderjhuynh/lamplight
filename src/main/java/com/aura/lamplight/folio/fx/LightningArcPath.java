package com.aura.lamplight.folio.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class LightningArcPath {
    private LightningArcPath() {}

    public static final int STABLE_LEVELS = 0;

    public record Strand(double[][] points, double[] s, boolean branch) {}

    public record Arc(Strand main, List<Strand> branches) {}

    public static Arc generate(final long seed, final int frame, final double[] from, final double[] to) {
        double[] axis = sub(to, from);
        double length = len(axis);
        if (length < 1.0E-4D) {
            Strand dot = new Strand(new double[][] {from.clone(), to.clone()}, new double[] {0.0D, 1.0D}, false);
            return new Arc(dot, List.of());
        }
        double[] fwd = scale(axis, 1.0D / length);
        double[] sideA = perpendicular(fwd);
        double[] sideB = cross(fwd, sideA);

        Random stable = new Random(mix(seed, 0x51ED270BL));
        Random fresh = new Random(mix(seed, 0x9E3779B1L * (frame + 1L)));

        int levels = clampInt((int) Math.ceil(Math.log(Math.max(2.0D, length * 2.6D)) / Math.log(2.0D)), 3, 6);
        double amplitude = Math.min(length * 0.19D, 1.5D);
        Strand main = displaced(from, fwd, sideA, sideB, length, levels, amplitude, stable, fresh, false);

        List<Strand> branches = new ArrayList<>();
        int forks = length > 3.5D ? 2 + stable.nextInt(2) : 1 + stable.nextInt(2);
        int n = main.points().length;
        for (int i = 0; i < forks; i++) {
            double band = (i + 0.35D + fresh.nextDouble() * 0.4D) / forks;
            int root = clampInt((int) Math.round((0.12D + 0.76D * band) * (n - 1)), 1, n - 2);
            double theta = fresh.nextDouble() * Math.PI * 2.0D;
            double[] outward = add(scale(sideA, Math.cos(theta)), scale(sideB, Math.sin(theta)));
            double[] dir = normalize(add(scale(fwd, 0.45D + fresh.nextDouble() * 0.35D), scale(outward, 0.9D)));
            double forkLength = length * (0.14D + fresh.nextDouble() * 0.14D) + 0.35D;
            double[] tip = add(main.points()[root], scale(dir, forkLength));
            double[] bFwd = normalize(sub(tip, main.points()[root]));
            double[] bA = perpendicular(bFwd);
            double[] bB = cross(bFwd, bA);
            Strand fork = displaced(main.points()[root], bFwd, bA, bB, forkLength, 3, forkLength * 0.2D, fresh, fresh, true);
            double sRoot = main.s()[root];
            double[] s = new double[fork.s().length];
            for (int k = 0; k < s.length; k++) {
                s[k] = sRoot + fork.s()[k] * 0.25D * (1.0D - sRoot);
            }
            branches.add(new Strand(fork.points(), s, true));
        }
        return new Arc(main, branches);
    }

    private static Strand displaced(
        final double[] origin, final double[] fwd, final double[] a, final double[] b,
        final double length, final int levels, final double amplitude,
        final Random stable, final Random fresh, final boolean branch
    ) {
        int n = 1 << levels;
        double[] offA = new double[n + 1];
        double[] offB = new double[n + 1];
        double amp = amplitude;
        for (int level = 1; level <= levels; level++) {
            Random rng = level <= STABLE_LEVELS ? stable : fresh;
            int step = n >> level;
            for (int mid = step; mid < n; mid += step * 2) {
                int lo = mid - step;
                int hi = mid + step;
                offA[mid] = (offA[lo] + offA[hi]) * 0.5D + (rng.nextDouble() * 2.0D - 1.0D) * amp;
                offB[mid] = (offB[lo] + offB[hi]) * 0.5D + (rng.nextDouble() * 2.0D - 1.0D) * amp;
            }
            amp *= 0.52D;
        }
        double[][] points = new double[n + 1][];
        double[] s = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            s[i] = t;
            double[] p = add(origin, scale(fwd, length * t));
            if (!branch || i > 0) {
                p = add(p, add(scale(a, offA[i]), scale(b, offB[i])));
            }
            points[i] = p;
        }
        return new Strand(points, s, branch);
    }

    private static long mix(final long seed, final long salt) {
        long z = seed * 0x9E3779B97F4A7C15L + salt;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int clampInt(final int v, final int lo, final int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double[] perpendicular(final double[] v) {
        double[] ref = Math.abs(v[1]) > 0.9D ? new double[] {1.0D, 0.0D, 0.0D} : new double[] {0.0D, 1.0D, 0.0D};
        return normalize(cross(v, ref));
    }

    private static double[] add(final double[] a, final double[] b) {
        return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    private static double[] sub(final double[] a, final double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] scale(final double[] a, final double k) {
        return new double[] {a[0] * k, a[1] * k, a[2] * k};
    }

    private static double[] cross(final double[] a, final double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double len(final double[] a) {
        return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static double[] normalize(final double[] a) {
        double l = len(a);
        return l < 1.0E-9D ? new double[] {0.0D, 1.0D, 0.0D} : scale(a, 1.0D / l);
    }
}
