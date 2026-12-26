package com.aura.lamplight.folio.client.claws;

import com.aura.lamplight.puppeteer.fpanims.CastPoses;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ClawFirstPerson {
    private ClawFirstPerson() {}

    private static final float[] GUARD = {0.0F, 0.60F, -0.72F, -0.68F, -0.10F, 0.52F, -0.85F, 0.0F};

    private static final float[][] RAKE = {
        GUARD,
        {0.18F, 0.82F, -0.52F, -0.62F, 0.38F, 0.66F, -0.65F, -35.0F},
        {0.45F, 0.10F, -0.56F, -0.90F, -0.72F, 0.26F, -0.64F, 45.0F},
        {0.62F, 0.00F, -0.70F, -0.86F, -0.82F, 0.06F, -0.57F, 55.0F},
        {1.0F, 0.60F, -0.72F, -0.68F, -0.10F, 0.52F, -0.85F, 0.0F}
    };

    private static final float[][] CROSS = {
        GUARD,
        {0.26F, 0.72F, -0.34F, -0.66F, 0.30F, 0.84F, -0.45F, -30.0F},
        {0.46F, 0.24F, -0.66F, -0.92F, -0.52F, 0.14F, -0.84F, 35.0F},
        {0.70F, 0.18F, -0.78F, -0.90F, -0.62F, -0.02F, -0.78F, 45.0F},
        {1.0F, 0.60F, -0.72F, -0.68F, -0.10F, 0.52F, -0.85F, 0.0F}
    };

    private static final float RAKE_SECONDS = 0.38F;
    private static final float CROSS_SECONDS = 0.52F;

    private static long startNanos;
    private static int step = -1;
    private static boolean mirrored;

    public static void swipe(final int comboStep, final boolean leftHanded) {
        step = comboStep;
        mirrored = leftHanded;
        startNanos = System.nanoTime();
    }

    public static void transform(final PoseStack poseStack, final HumanoidArm arm, final boolean mainArm) {
        float[] v = GUARD;
        if (step >= 0) {
            boolean cross = step == 2;
            float u = (System.nanoTime() - startNanos) / 1.0E9F / (cross ? CROSS_SECONDS : RAKE_SECONDS);
            if (u >= 1.0F) {
                step = -1;
            } else if (cross || (step == 0) == mainArm) {
                v = sample(cross ? CROSS : RAKE, u);
            }
        }
        float m = arm == HumanoidArm.LEFT ? -1.0F : 1.0F;
        float lift = step == 2 && !mainArm && v != GUARD ? 0.09F : 0.0F;

        double[] rs = CastPoses.REST_SHOULDER;
        double[] rd = CastPoses.REST_DIR;
        Vector3f restDir = new Vector3f((float) rd[0] * m, (float) rd[1], (float) rd[2]).normalize();
        Vector3f dir = new Vector3f(v[4] * m, v[5], v[6]).normalize();
        Quaternionf rotation = new Quaternionf().rotationTo(restDir, dir);
        if (v[7] != 0.0F) {
            rotation.premul(new Quaternionf().fromAxisAngleDeg(dir, v[7] * m));
        }
        poseStack.translate(v[1] * m, v[2] + lift, v[3]);
        poseStack.mulPose(rotation);
        poseStack.translate((float) -rs[0] * m, (float) -rs[1], (float) -rs[2]);
    }

    private static float[] sample(final float[][] keys, final float u) {
        int i = 0;
        while (i < keys.length - 2 && u > keys[i + 1][0]) {
            i++;
        }
        float[] a = keys[i];
        float[] b = keys[i + 1];
        float f = Math.max(0.0F, Math.min(1.0F, (u - a[0]) / Math.max(1.0E-4F, b[0] - a[0])));
        f = f * f * (3.0F - 2.0F * f);
        float[] out = new float[a.length];
        for (int k = 0; k < a.length; k++) {
            out[k] = a[k] + (b[k] - a[k]) * f;
        }
        return out;
    }
}
