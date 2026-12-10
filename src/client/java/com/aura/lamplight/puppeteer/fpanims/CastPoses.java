package com.aura.lamplight.puppeteer.fpanims;

import com.aura.lamplight.folio.spell.CastPose;
import java.util.EnumMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public final class CastPoses {
    private CastPoses() {}

    public static final double[] REST_SHOULDER = {0.504, -0.819, -0.663};
    public static final double[] REST_DIR = {0.334, 0.47, -0.817};

    public record Key(float t, double sx, double sy, double sz, double dx, double dy, double dz, float twist) {}

    @FunctionalInterface
    public interface Wobble {
        void apply(float seconds, float side, boolean main, double[] out);
    }

    public record Def(Key[] main, @Nullable Key[] off, float seconds, float holdAt, @Nullable Wobble wobble) {
        public boolean held() {
            return holdAt >= 0.0F;
        }
    }

    private static final Key REST_START = k(0, REST_SHOULDER, REST_DIR, 0);

    private static Key k(final float t, final double[] s, final double[] d, final float twist) {
        return new Key(t, s[0], s[1], s[2], d[0], d[1], d[2], twist);
    }

    private static Key k(final float t, final double sx, final double sy, final double sz,
                         final double dx, final double dy, final double dz, final float twist) {
        return new Key(t, sx, sy, sz, dx, dy, dz, twist);
    }

    private static Key rest(final float t) {
        return k(t, REST_SHOULDER, REST_DIR, 0);
    }

    private static final Map<CastPose, Def> DEFS = new EnumMap<>(CastPose.class);

    static {
        DEFS.put(CastPose.PALM, new Def(new Key[] {
            rest(0),
            k(0.24f, 0.50, -0.72, -0.60, -0.10, 0.70, -0.70, -10),
            k(0.40f, 0.42, -0.62, -0.80, -0.12, 0.42, -0.90, 0),
            k(0.62f, 0.42, -0.64, -0.78, -0.10, 0.45, -0.89, 0),
            rest(1)}, null, 0.50F, -1, null));

        DEFS.put(CastPose.RAISE, new Def(new Key[] {
            rest(0),
            k(0.35f, 0.40, -0.50, -0.55, -0.05, 0.98, -0.20, 20),
            k(0.55f, 0.40, -0.50, -0.55, -0.05, 0.98, -0.20, 20),
            k(0.68f, 0.38, -0.66, -0.80, -0.10, 0.30, -0.95, 0),
            k(0.85f, 0.40, -0.68, -0.80, -0.10, 0.35, -0.93, 0),
            rest(1)}, null, 0.75F, -1, null));

        DEFS.put(CastPose.SLAM, new Def(new Key[] {
            rest(0),
            k(0.32f, 0.40, -0.55, -0.55, 0.0, 0.98, -0.20, 0),
            k(0.46f, 0.40, -0.30, -0.80, 0.0, -0.70, -0.70, 0),
            k(0.70f, 0.40, -0.32, -0.80, 0.0, -0.66, -0.75, 0),
            rest(1)}, null, 0.65F, -1, null));

        DEFS.put(CastPose.SLASH, new Def(new Key[] {
            rest(0),
            k(0.25f, 0.60, -0.72, -0.62, 0.55, 0.55, -0.62, 0),
            k(0.55f, -0.05, -0.75, -0.80, -0.75, 0.30, -0.60, 0),
            k(0.75f, -0.05, -0.78, -0.80, -0.70, 0.30, -0.65, 0),
            rest(1)}, null, 0.55F, -1, null));

        DEFS.put(CastPose.SIGIL, new Def(new Key[] {
            rest(0),
            k(0.25f, 0.45, -0.70, -0.70, -0.25, 0.65, -0.72, 0),
            k(0.80f, 0.45, -0.70, -0.70, -0.25, 0.65, -0.72, 0),
            rest(1)}, null, 0.95F, -1,
            (t, side, main, o) -> {
                double a = t * 9.0;
                o[3] = Math.cos(a) * 0.10;
                o[4] = Math.sin(a) * 0.10;
            }));

        DEFS.put(CastPose.CLENCH, new Def(new Key[] {
            rest(0),
            k(0.30f, 0.45, -0.70, -0.70, -0.55, 0.62, -0.56, 50),
            k(0.55f, 0.45, -0.66, -0.68, -0.62, 0.64, -0.46, 60),
            k(0.80f, 0.50, -0.78, -0.74, -0.20, 0.62, -0.75, 0),
            rest(1)}, null, 0.75F, -1,
            (t, side, main, o) -> o[6] = Math.sin(t * 38.0) * 3.0));

        DEFS.put(CastPose.BLESS, new Def(new Key[] {
            rest(0),
            k(0.30f, 0.48, -0.78, -0.80, -0.08, 0.40, -0.91, 85),
            k(0.75f, 0.48, -0.78, -0.80, -0.08, 0.42, -0.90, 85),
            rest(1)}, new Key[] {
            rest(0),
            k(0.30f, 0.45, -0.62, -0.62, -0.30, 0.90, -0.30, 20),
            k(0.75f, 0.45, -0.62, -0.62, -0.30, 0.90, -0.30, 20),
            rest(1)}, 1.20F, 0.30F,
            (t, side, main, o) -> o[1] = Math.sin(t * 2.2) * 0.012));

        DEFS.put(CastPose.NOVA, new Def(new Key[] {
            rest(0),
            k(0.30f, 0.35, -0.70, -0.70, -0.40, 0.50, -0.77, 0),
            k(0.50f, 0.35, -0.70, -0.70, -0.40, 0.50, -0.77, 0),
            k(0.62f, 0.70, -0.60, -0.60, 0.70, 0.20, -0.68, 0),
            k(0.85f, 0.65, -0.65, -0.65, 0.60, 0.25, -0.75, 0),
            rest(1)}, null, 0.80F, -1, null));
        DEFS.put(CastPose.NOVA, withOff(DEFS.get(CastPose.NOVA)));

        DEFS.put(CastPose.SPREAD, new Def(new Key[] {
            rest(0),
            k(0.30f, 0.48, -0.72, -0.70, 0.15, 0.30, -0.94, 0),
            k(0.45f, 0.48, -0.72, -0.72, 0.15, 0.30, -0.94, 0),
            rest(1)}, new Key[] {
            rest(0),
            k(0.30f, 0.48, -0.72, -0.70, 0.15, 0.30, -0.94, 0),
            k(0.45f, 0.48, -0.72, -0.72, 0.15, 0.30, -0.94, 0),
            rest(1)}, 0.80F, 0.35F,
            (t, side, main, o) -> {
                o[3] = Math.sin(t * 1.7 + (main ? 0 : 1.6)) * 0.10;
                o[4] = Math.sin(t * 2.3 + (main ? 0.5 : 2.0)) * 0.04;
                o[1] = Math.sin(t * 3.1) * 0.006;
                o[6] = Math.sin(t * 22.0 + side) * 1.5;
            }));

        DEFS.put(CastPose.GUARD, new Def(new Key[] {
            rest(0),
            k(0.35f, 0.40, -0.62, -0.72, -0.25, 0.85, -0.45, 30),
            k(0.50f, 0.40, -0.62, -0.72, -0.25, 0.85, -0.45, 30),
            rest(1)}, new Key[] {
            rest(0),
            k(0.35f, 0.40, -0.62, -0.72, -0.25, 0.85, -0.45, 30),
            k(0.50f, 0.40, -0.62, -0.72, -0.25, 0.85, -0.45, 30),
            rest(1)}, 0.60F, 0.35F,
            (t, side, main, o) -> o[1] = Math.sin(t * 4.0) * 0.008));

        Wobble jab = (t, side, main, o) -> {
            double p = Math.max(0.0, Math.sin(t * 15.0 + (main ? 0.0 : Math.PI)));
            p *= p;
            o[2] = -0.30 * p;
            o[1] = 0.06 * p;
            o[3] = 0.30 * p * -1.0;
            o[4] = -0.35 * p;
            o[5] = -0.40 * p;
        };
        DEFS.put(CastPose.FLURRY, new Def(new Key[] {
            rest(0),
            k(0.30f, 0.40, -0.66, -0.72, -0.25, 0.75, -0.55, 30),
            k(0.50f, 0.40, -0.66, -0.72, -0.25, 0.75, -0.55, 30),
            rest(1)}, new Key[] {
            rest(0),
            k(0.30f, 0.40, -0.66, -0.72, -0.25, 0.75, -0.55, 30),
            k(0.50f, 0.40, -0.66, -0.72, -0.25, 0.75, -0.55, 30),
            rest(1)}, 0.60F, 0.35F, jab));

        DEFS.put(CastPose.LAUNCH, new Def(new Key[] {
            rest(0),
            k(0.35f, 0.50, -0.85, -0.50, 0.20, -0.80, -0.20, 0),
            k(0.55f, 0.45, -0.70, -0.75, 0.10, 0.35, -0.93, 0),
            k(0.75f, 0.45, -0.72, -0.75, 0.10, 0.30, -0.95, 0),
            rest(1)}, new Key[] {
            rest(0),
            k(0.35f, 0.50, -0.85, -0.50, 0.20, -0.80, -0.20, 0),
            k(0.55f, 0.45, -0.70, -0.75, 0.10, 0.35, -0.93, 0),
            k(0.75f, 0.45, -0.72, -0.75, 0.10, 0.30, -0.95, 0),
            rest(1)}, 0.65F, -1, null));

        DEFS.put(CastPose.DIVE, new Def(new Key[] {
            rest(0),
            k(0.35f, 0.40, -0.50, -0.55, -0.05, 0.98, -0.20, 0),
            k(0.50f, 0.40, -0.50, -0.55, -0.05, 0.98, -0.20, 0),
            k(0.62f, 0.40, -0.30, -0.80, 0.0, -0.70, -0.70, 0),
            k(0.85f, 0.40, -0.32, -0.80, 0.0, -0.66, -0.75, 0),
            rest(1)}, new Key[] {
            rest(0),
            k(0.35f, 0.40, -0.50, -0.55, -0.05, 0.98, -0.20, 0),
            k(0.50f, 0.40, -0.50, -0.55, -0.05, 0.98, -0.20, 0),
            k(0.62f, 0.40, -0.30, -0.80, 0.0, -0.70, -0.70, 0),
            k(0.85f, 0.40, -0.32, -0.80, 0.0, -0.66, -0.75, 0),
            rest(1)}, 0.85F, -1, null));
    }

    private static Def withOff(final Def def) {
        return new Def(def.main(), def.main(), def.seconds(), def.holdAt(), def.wobble());
    }

    public static @Nullable Def get(final CastPose pose) {
        return DEFS.get(pose);
    }

    public static boolean animated(final CastPose pose) {
        return DEFS.containsKey(pose);
    }

    static Key restStart() {
        return REST_START;
    }
}
