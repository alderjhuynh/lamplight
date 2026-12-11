package com.aura.lamplight.puppeteer.fpanims;

import com.aura.lamplight.folio.client.SpellbookClientState;
import com.aura.lamplight.folio.spell.CastPose;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.Spells;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@SuppressWarnings("all")
public final class CastAnimator {
    private CastAnimator() {}

    private static CastPoses.@Nullable Def active;
    private static CastPose activePose = CastPose.NONE;
    private static float time;
    private static float holdSeconds;
    private static boolean flip;
    private static boolean wasCasting;
    private static long lastNanos;
    private static float clock;
    private static HumanoidArm mainArm = HumanoidArm.RIGHT;

    public static void trigger(final CastPose pose, final int stage, final int holdTicks) {
        CastPoses.Def def = CastPoses.get(pose);
        if (def == null) {
            return;
        }
        active = def;
        activePose = pose;
        time = 0.0F;
        holdSeconds = holdTicks / 20.0F;
        flip = (stage & 1) == 1;
    }

    public static boolean isActive() {
        return active != null;
    }

    public static CastPose pose() {
        return active == null ? CastPose.NONE : activePose;
    }

    public static void update(final HumanoidArm main) {
        mainArm = main;
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        clock += dt;

        boolean casting = SpellbookClientState.isCasting();
        Spell spell = casting ? currentSpell() : null;
        if (casting && !wasCasting && spell != null) {
            CastPose pose = spell.pose();
            if (CastPoses.animated(pose)) {
                trigger(pose, 0, 0);
            }
        }
        boolean heldBySpell = casting && spell != null && spell.pose() == activePose;
        wasCasting = casting;

        if (active == null) {
            return;
        }
        float hold = active.holdAt() * active.seconds();
        boolean holding = active.held() && (heldBySpell || holdSeconds > 0.0F);
        if (holdSeconds > 0.0F) {
            holdSeconds -= dt;
        }
        if (holding && time >= hold) {
            time = hold;
        } else {
            time += dt;
        }
        if (time >= active.seconds()) {
            active = null;
            activePose = CastPose.NONE;
        }
    }

    private static @Nullable Spell currentSpell() {
        Identifier id = Identifier.tryParse(SpellbookClientState.castingSpell());
        return id == null ? null : Spells.byId(id);
    }

    public static boolean controls(final HumanoidArm arm) {
        if (active == null) {
            return false;
        }
        if (active.off() != null) {
            return true;
        }
        return arm == (flip ? mainArm.getOpposite() : mainArm);
    }

    public static void transform(final PoseStack poseStack, final HumanoidArm arm) {
        CastPoses.Def def = active;
        if (def == null) {
            return;
        }
        boolean isMainArm = arm == mainArm;
        boolean leading = arm == (flip ? mainArm.getOpposite() : mainArm);
        CastPoses.Key[] keys = leading ? def.main() : def.off();
        if (keys == null) {
            return;
        }
        float u = Math.min(1.0F, time / def.seconds());
        double[] v = sample(keys, u);

        if (def.wobble() != null) {
            double[] o = new double[7];
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            def.wobble().apply(clock, side, leading, o);
            for (int i = 0; i < 6; i++) {
                v[i] += o[i];
            }
            v[6] += o[6];
        }

        boolean left = arm == HumanoidArm.LEFT;
        double m = left ? -1.0 : 1.0;
        double sx = v[0] * m;
        double sy = v[1];
        double sz = v[2];
        Vector3f dir = new Vector3f((float) (v[3] * m), (float) v[4], (float) v[5]).normalize();
        float twist = (float) (v[6] * m);

        double[] rs = CastPoses.REST_SHOULDER;
        double[] rd = CastPoses.REST_DIR;
        Vector3f restDir = new Vector3f((float) (rd[0] * m), (float) rd[1], (float) rd[2]).normalize();

        Quaternionf rot = new Quaternionf().rotationTo(restDir, dir);
        if (twist != 0.0F) {
            rot.premul(new Quaternionf().fromAxisAngleDeg(dir, twist));
        }

        poseStack.translate(sx, sy, sz);
        poseStack.mulPose(rot);
        poseStack.translate(-rs[0] * m, -rs[1], -rs[2]);
    }

    private static double[] sample(final CastPoses.Key[] keys, final float u) {
        int i = 0;
        while (i < keys.length - 2 && u > keys[i + 1].t()) {
            i++;
        }
        CastPoses.Key a = keys[i];
        CastPoses.Key b = keys[i + 1];
        float span = Math.max(1.0E-4F, b.t() - a.t());
        float f = Math.max(0.0F, Math.min(1.0F, (u - a.t()) / span));
        f = f * f * (3.0F - 2.0F * f);
        return new double[] {
            lerp(a.sx(), b.sx(), f), lerp(a.sy(), b.sy(), f), lerp(a.sz(), b.sz(), f),
            lerp(a.dx(), b.dx(), f), lerp(a.dy(), b.dy(), f), lerp(a.dz(), b.dz(), f),
            lerp(a.twist(), b.twist(), f)
        };
    }

    private static double lerp(final double a, final double b, final double f) {
        return a + (b - a) * f;
    }

    public static void reset() {
        active = null;
        activePose = CastPose.NONE;
        wasCasting = false;
    }
}
