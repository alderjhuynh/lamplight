package com.aura.lamplight.folio.client.wind.phantom;

import com.aura.lamplight.folio.spell.PhantomTimeline;

final class PhantomRig {
    private PhantomRig() {}

    interface Sink {
        void vertex(float x, float y, float z, float u, float v, float mx, float my, float mz,
                    float r, float g, float b);
    }

    record Pose(float lean, float twist, float headX, float headY,
                float raX, float raY, float raZ, float laX, float laY, float laZ,
                float rlX, float rlZ, float llX, float llZ, float wrist, float roll) {}

    private static final Pose READY = new Pose(22, 28, -14, -22,
        35, 0, 24, -48, 24, 0, 26, 4, -30, -4, 20, 0);
    private static final Pose LUNGE = new Pose(46, 34, -38, -30,
        62, 20, 30, -82, 10, -6, 56, 4, -58, -4, 62, 0);
    private static final Pose WINDUP = new Pose(14, 62, -6, -52,
        -95, 92, 20, -74, 34, 0, 30, 8, -38, -8, 82, 90);
    private static final Pose SMEAR = new Pose(24, 4, -16, -6,
        -90, 12, 6, -20, 0, -26, 36, 8, -46, -8, 84, 90);
    private static final Pose STRIKE = new Pose(30, -46, -20, 38,
        -84, -52, 0, 46, 0, -48, 46, 10, -54, -10, 76, 90);
    private static final Pose SETTLE = new Pose(24, -52, -16, 44,
        -62, -60, -10, 40, 0, -42, 40, 10, -48, -10, 70, 90);

    static Pose poseAt(final float age) {
        if (age < PhantomTimeline.FORMED) {
            return READY;
        }
        if (age < PhantomTimeline.ARRIVE - 1) {
            return LUNGE;
        }
        if (age < PhantomTimeline.STRIKE) {
            return WINDUP;
        }
        if (age < PhantomTimeline.STRIKE + 1) {
            return SMEAR;
        }
        return age < 14 ? STRIKE : SETTLE;
    }

    static float dissolveAt(final float age) {
        if (age < PhantomTimeline.FORMED) {
            return clamp(0.85F - age / PhantomTimeline.FORMED * 0.95F);
        }
        if (age > PhantomTimeline.FADE) {
            return clamp((age - PhantomTimeline.FADE) / (PhantomTimeline.END - PhantomTimeline.FADE));
        }
        return 0.0F;
    }

    static float travelAt(final float age) {
        float t = clamp((age - PhantomTimeline.FORMED) / (PhantomTimeline.ARRIVE - PhantomTimeline.FORMED));
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    private record M(float a, float b, float c, float x, float d, float e, float f, float y,
                     float g, float h, float i, float z) {
        static final M ID = new M(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0);

        M mul(final M o) {
            return new M(
                a * o.a + b * o.d + c * o.g, a * o.b + b * o.e + c * o.h, a * o.c + b * o.f + c * o.i,
                a * o.x + b * o.y + c * o.z + x,
                d * o.a + e * o.d + f * o.g, d * o.b + e * o.e + f * o.h, d * o.c + e * o.f + f * o.i,
                d * o.x + e * o.y + f * o.z + y,
                g * o.a + h * o.d + i * o.g, g * o.b + h * o.e + i * o.h, g * o.c + h * o.f + i * o.i,
                g * o.x + h * o.y + i * o.z + z);
        }

        M move(final float tx, final float ty, final float tz) {
            return mul(new M(1, 0, 0, tx, 0, 1, 0, ty, 0, 0, 1, tz));
        }

        M rx(final float deg) {
            float s = sin(deg), k = cos(deg);
            return mul(new M(1, 0, 0, 0, 0, k, -s, 0, 0, s, k, 0));
        }

        M ry(final float deg) {
            float s = sin(deg), k = cos(deg);
            return mul(new M(k, 0, s, 0, 0, 1, 0, 0, -s, 0, k, 0));
        }

        M rz(final float deg) {
            float s = sin(deg), k = cos(deg);
            return mul(new M(k, -s, 0, 0, s, k, 0, 0, 0, 0, 1, 0));
        }

        float[] at(final float px, final float py, final float pz) {
            return new float[] {a * px + b * py + c * pz + x, d * px + e * py + f * pz + y, g * px + h * py + i * pz + z};
        }
    }

    private static float[] world(final float[] p, final float yaw) {
        float x = -p[0] / 16.0F * 0.9375F;
        float y = (1.501F - p[1] / 16.0F) * 0.9375F;
        float z = p[2] / 16.0F * 0.9375F;
        float s = sin(180.0F - yaw), k = cos(180.0F - yaw);
        return new float[] {x * k + z * s, y, -x * s + z * k};
    }

    private record Joints(M head, M body, M rightArm, M leftArm, M rightLeg, M leftLeg) {}

    private static final float[] HEAD_AT = {0, 0}, BODY_AT = {0, 0}, RIGHT_ARM_AT = {-5, 2}, LEFT_ARM_AT = {5, 2},
        RIGHT_LEG_AT = {-2, 12}, LEFT_LEG_AT = {2, 12};

    private static Joints joints(final Pose pose, final boolean left) {
        float side = left ? -1.0F : 1.0F;
        float rlX = left ? pose.llX : pose.rlX;
        float llX = left ? pose.rlX : pose.llX;
        float drop = 12.0F * (1.0F - Math.max(cos(rlX), cos(llX)));
        M ground = M.ID.move(0, drop, 0);
        M upper = ground.move(0, 12, 0).ry(pose.twist * side).rx(pose.lean).move(0, -12, 0);
        M sword = arm(upper, left ? 5 : -5, pose.raX, pose.raY * side, pose.raZ * side);
        M off = arm(upper, left ? -5 : 5, pose.laX, pose.laY * side, pose.laZ * side);
        return new Joints(
            upper.ry(pose.headY * side).rx(pose.headX),
            upper,
            left ? off : sword,
            left ? sword : off,
            ground.move(-1.9F, 12, 0).rz((left ? -pose.llZ : pose.rlZ)).rx(rlX),
            ground.move(1.9F, 12, 0).rz((left ? -pose.rlZ : pose.llZ)).rx(llX));
    }

    private static M arm(final M upper, final float pivotX, final float x, final float y, final float z) {
        return upper.move(pivotX, 2, 0).rz(z).ry(y).rx(x);
    }

    record Layers(boolean hat, boolean jacket, boolean rightSleeve, boolean leftSleeve,
                  boolean rightPants, boolean leftPants) {}

    static void figure(final Sink sink, final Pose pose, final float yaw, final boolean slim,
                       final boolean leftHanded, final Layers layers, final float dissolve, final float inflate) {
        Joints j = joints(pose, leftHanded);
        boolean outer = inflate <= 0.0F;
        int aw = slim ? 3 : 4;
        float rax = slim ? -2 : -3;

        box(sink, j.head, HEAD_AT, yaw, 0, 0, -4, -8, -4, 8, 8, 8, inflate, dissolve);
        box(sink, j.body, BODY_AT, yaw, 16, 16, -4, 0, -2, 8, 12, 4, inflate, dissolve);
        box(sink, j.rightArm, RIGHT_ARM_AT, yaw, 40, 16, rax, -2, -2, aw, 12, 4, inflate, dissolve);
        box(sink, j.leftArm, LEFT_ARM_AT, yaw, 32, 48, -1, -2, -2, aw, 12, 4, inflate, dissolve);
        box(sink, j.rightLeg, RIGHT_LEG_AT, yaw, 0, 16, -2, 0, -2, 4, 12, 4, inflate, dissolve);
        box(sink, j.leftLeg, LEFT_LEG_AT, yaw, 16, 48, -2, 0, -2, 4, 12, 4, inflate, dissolve);
        if (!outer) {
            return;
        }
        if (layers.hat) {
            box(sink, j.head, HEAD_AT, yaw, 32, 0, -4, -8, -4, 8, 8, 8, 0.5F, dissolve);
        }
        if (layers.jacket) {
            box(sink, j.body, BODY_AT, yaw, 16, 32, -4, 0, -2, 8, 12, 4, 0.25F, dissolve);
        }
        if (layers.rightSleeve) {
            box(sink, j.rightArm, RIGHT_ARM_AT, yaw, 40, 32, rax, -2, -2, aw, 12, 4, 0.25F, dissolve);
        }
        if (layers.leftSleeve) {
            box(sink, j.leftArm, LEFT_ARM_AT, yaw, 48, 48, -1, -2, -2, aw, 12, 4, 0.25F, dissolve);
        }
        if (layers.rightPants) {
            box(sink, j.rightLeg, RIGHT_LEG_AT, yaw, 0, 32, -2, 0, -2, 4, 12, 4, 0.25F, dissolve);
        }
        if (layers.leftPants) {
            box(sink, j.leftLeg, LEFT_LEG_AT, yaw, 0, 48, -2, 0, -2, 4, 12, 4, 0.25F, dissolve);
        }
    }

    private static final int[][] FACES = {
        {5, 4, 0, 1},
        {3, 2, 6, 7},
        {0, 4, 6, 2},
        {1, 0, 2, 3},
        {5, 1, 3, 7},
        {4, 5, 7, 6},
    };

    private static void box(final Sink sink, final M m, final float[] rest, final float yaw, final int tu, final int tv,
                            final float x, final float y, final float z, final int w, final int h, final int d,
                            final float grow, final float dissolve) {
        float[][] uv = {
            {tu + d, tv, tu + d + w, tv + d},
            {tu + d + w, tv + d, tu + d + w + w, tv},
            {tu, tv + d, tu + d, tv + d + h},
            {tu + d, tv + d, tu + d + w, tv + d + h},
            {tu + d + w, tv + d, tu + d + w + d, tv + d + h},
            {tu + d + w + d, tv + d, tu + d + w + d + w, tv + d + h},
        };
        for (int f = 0; f < FACES.length; f++) {
            float[][] model = new float[4][];
            float[][] at = new float[4][];
            for (int i = 0; i < 4; i++) {
                int c = FACES[f][i];
                float px = (c & 1) != 0 ? x + w + grow : x - grow;
                float py = (c & 2) != 0 ? y + h + grow : y - grow;
                float pz = (c & 4) != 0 ? z + d + grow : z - grow;
                model[i] = new float[] {rest[0] + px, rest[1] + py, pz};
                at[i] = world(m.at(px, py, pz), yaw);
            }
            float shade = shade(at);
            float[] r = uv[f];
            float[][] tex = {{r[2], r[1]}, {r[0], r[1]}, {r[0], r[3]}, {r[2], r[3]}};
            for (int i = 0; i < 4; i++) {
                sink.vertex(at[i][0], at[i][1], at[i][2], tex[i][0] / 64.0F, tex[i][1] / 64.0F,
                    model[i][0], model[i][1], model[i][2], shade, dissolve, 0.0F);
            }
        }
    }

    private static float shade(final float[][] q) {
        float ax = q[2][0] - q[0][0], ay = q[2][1] - q[0][1], az = q[2][2] - q[0][2];
        float bx = q[3][0] - q[1][0], by = q[3][1] - q[1][1], bz = q[3][2] - q[1][2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0E-6F) {
            return 1.0F;
        }
        float up = Math.abs(ny) / len;
        float side = Math.abs(nx) / len;
        return clamp(0.80F + 0.20F * up - 0.10F * side);
    }

    private static final float PIXEL = 1.2F;
    private static final int ALONG_MIN = -5, ALONG_MAX = 26, WIDE_MIN = -6, WIDE_MAX = 6;

    static int bladePixel(final int i, final int w) {
        if (i == -5) {
            return w >= -1 && w <= 2 ? 0 : -1;
        }
        if (i >= -4 && i <= 0) {
            return w == 0 || w == 1 ? (((i + w) & 1) == 0 ? 0 : 1) : -1;
        }
        if (i == 1 || i == 2) {
            return w >= -3 && w <= 4 ? (w == -3 || w == 4 || i == 1 ? 0 : 1) : -1;
        }
        if (i < 3 || i > 24) {
            return -1;
        }
        float t = (i - 3) / 21.0F;
        int curve = -Math.round(3.0F * t * t);
        int spine = -1 + curve;
        int edge = 3 + curve - Math.max(0, i - 21);
        if (w < spine || w > edge) {
            return -1;
        }
        if (w == edge) {
            return 3;
        }
        return w == spine ? 1 : 2;
    }

    static void blade(final Sink sink, final Pose pose, final float yaw, final boolean slim,
                      final boolean leftHanded, final float dissolve) {
        Joints j = joints(pose, leftHanded);
        float armCentre = slim ? 0.5F : 1.0F;
        M hand = (leftHanded ? j.leftArm : j.rightArm)
            .move(leftHanded ? armCentre : -armCentre, 9, 0)
            .rx(pose.wrist)
            .rz(pose.roll * (leftHanded ? -1.0F : 1.0F));
        for (int i = ALONG_MIN; i <= ALONG_MAX; i++) {
            for (int w = WIDE_MIN; w <= WIDE_MAX; w++) {
                int tone = bladePixel(i, w);
                if (tone < 0) {
                    continue;
                }
                float x0 = -PIXEL * 0.5F, x1 = PIXEL * 0.5F;
                if (i == 1 || i == 2) {
                    x0 -= PIXEL * 0.5F;
                    x1 += PIXEL * 0.5F;
                }
                float y0 = (w - 0.5F) * PIXEL, y1 = y0 + PIXEL;
                float z1 = -i * PIXEL, z0 = z1 - PIXEL;
                cube(sink, hand, yaw, x0, y0, z0, x1, y1, z1, i, w, tone, dissolve);
            }
        }
    }

    private static void cube(final Sink sink, final M m, final float yaw,
                             final float x0, final float y0, final float z0,
                             final float x1, final float y1, final float z1,
                             final int i, final int w, final int tone, final float dissolve) {
        for (int f = 0; f < FACES.length; f++) {
            if ((f == 0 && bladePixel(i, w - 1) >= 0) || (f == 1 && bladePixel(i, w + 1) >= 0)
                || (f == 3 && bladePixel(i + 1, w) >= 0) || (f == 5 && bladePixel(i - 1, w) >= 0)) {
                continue;
            }
            float[][] local = new float[4][];
            float[][] at = new float[4][];
            for (int k = 0; k < 4; k++) {
                int c = FACES[f][k];
                float px = (c & 1) != 0 ? x1 : x0, py = (c & 2) != 0 ? y1 : y0, pz = (c & 4) != 0 ? z1 : z0;
                local[k] = new float[] {px, py, -pz};
                at[k] = world(m.at(px, py, pz), yaw);
            }
            float shade = shade(at);
            for (int k = 0; k < 4; k++) {
                sink.vertex(at[k][0], at[k][1], at[k][2], 0.0F, 0.0F,
                    local[k][0], local[k][1], local[k][2], shade, dissolve, tone / 3.0F);
            }
        }
    }

    private static final float SLASH_HALF = 2.9F;

    static void slash(final Sink sink, final float yaw, final boolean leftHanded,
                      final float reveal, final float dissolve) {
        slash(sink, yaw, leftHanded, 27.0F, 0.95F, reveal, dissolve);
    }

    static void slash(final Sink sink, final float yaw, final boolean leftHanded, final float roll,
                      final float height, final float reveal, final float dissolve) {
        float mirror = leftHanded ? -1.0F : 1.0F;
        float fx = -sin(yaw), fz = cos(yaw);
        float rx = -cos(yaw), rz = -sin(yaw);
        float tiltC = cos(roll), tiltS = sin(roll) * mirror;
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (float[] c : corners) {
            float a = c[0] * SLASH_HALF, b = c[1] * SLASH_HALF;
            float x = rx * a * tiltC + fx * b;
            float y = height + a * tiltS + b * 0.36F;
            float z = rz * a * tiltC + fz * b;
            sink.vertex(x, y, z, a * mirror, b, 0, 0, 0, 1.0F, dissolve, reveal);
        }
    }

    private static float sin(final float degrees) {
        return (float) Math.sin(Math.toRadians(degrees));
    }

    private static float cos(final float degrees) {
        return (float) Math.cos(Math.toRadians(degrees));
    }

    private static float clamp(final float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }
}
