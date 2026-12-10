package com.aura.lamplight.folio.client.fx;

import com.aura.lamplight.folio.fx.HullBeamPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class HullBeams {
    private HullBeams() {}

    private static final class Active {
        final HullBeamPayload p;
        final long start;
        final float phase;

        Active(final HullBeamPayload p, final long start) {
            this.p = p;
            this.start = start;
            this.phase = (float) (Math.random() * 360.0D);
        }
    }

    private static final List<Active> ACTIVE = new ArrayList<>();

    public static void init() {
        HullRenderTypes.init();
        ClientPlayNetworking.registerGlobalReceiver(HullBeamPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                ClientLevel level = context.client().level;
                if (level != null) {
                    ACTIVE.add(new Active(payload, level.getGameTime()));
                }
            }));
        LevelRenderEvents.COLLECT_SUBMITS.register(HullBeams::collect);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
            (handler, client) -> ACTIVE.clear());
    }

    private static void collect(final LevelRenderContext ctx) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        PoseStack pose = ctx.poseStack();
        SubmitNodeCollector collector = ctx.submitNodeCollector();
        CameraRenderState camera = ctx.levelState().cameraRenderState;
        if (level == null || pose == null || collector == null || camera == null || !camera.initialized || camera.pos == null) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long now = level.getGameTime();

        ACTIVE.removeIf(a -> now - a.start > a.p.life());
        for (Active a : ACTIVE) {
            draw(a, (now - a.start) + partial, pose, collector, camera);
        }
    }

    private static void draw(final Active a, final float age, final PoseStack pose,
                             final SubmitNodeCollector collector, final CameraRenderState camera) {
        HullBeamPayload p = a.p;
        float life = Math.max(1, p.life());
        float t = Mth.clamp(age / life, 0.0F, 1.0F);
        float grow = Mth.clamp(age / Math.max(2.0F, life * 0.12F), 0.0F, 1.0F);
        grow = 1.0F - (1.0F - grow) * (1.0F - grow);
        float fade = t < 0.65F ? 1.0F : Mth.clamp(1.0F - (t - 0.65F) / 0.35F, 0.0F, 1.0F);
        float width = p.radius() * grow * (0.35F + 0.65F * fade);
        if (width <= 1.0E-3F || fade <= 0.0F) {
            return;
        }

        float length = p.style() == HullBeamPayload.CUBE ? p.length() * grow : p.length() * Math.max(0.05F, grow);
        float spin = a.phase + p.spin() * age;

        Vector3f dir = new Vector3f(p.dx(), p.dy(), p.dz()).normalize();
        Quaternionf aim = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, dir.x, dir.y, dir.z);

        pose.pushPose();
        try {
            pose.translate((float) (p.x() - camera.pos.x), (float) (p.y() - camera.pos.y), (float) (p.z() - camera.pos.z));
            pose.mulPose(aim);
            if (p.style() == HullBeamPayload.CUBE) {
                pose.mulPose(new Quaternionf().rotationYXZ(
                    (float) Math.toRadians(spin), (float) Math.toRadians(spin * 0.63F), 0.0F));
            } else {
                pose.mulPose(new Quaternionf().rotationY((float) Math.toRadians(spin)));
            }

            boolean cube = p.style() == HullBeamPayload.CUBE;
            float y0 = cube ? -width : 0.0F;
            float y1 = cube ? width : length;
            float hullW = width * 1.55F + 0.02F;
            float glowW = width * 2.6F + 0.05F;
            float coreW = width * 0.62F;
            float hy0 = cube ? -hullW : -0.02F;
            float hy1 = cube ? hullW : length + 0.02F;
            float gy0 = cube ? -glowW : -0.04F;
            float gy1 = cube ? glowW : length + 0.04F;

            int core = withAlpha(p.coreArgb(), fade);
            int hull = withAlpha(p.hullArgb(), 0.78F * fade);
            int glow = withAlpha(p.hullArgb(), 0.16F * fade);

            collector.order(1).submitCustomGeometry(pose, HullRenderTypes.CORE, (pp, vc) ->
                box(vc, pp, coreW, cube ? -coreW : y0, cube ? coreW : y1, core, false));
            collector.order(2).submitCustomGeometry(pose, HullRenderTypes.HULL, (pp, vc) ->
                box(vc, pp, hullW, hy0, hy1, hull, true));
            collector.order(3).submitCustomGeometry(pose, HullRenderTypes.GLOW, (pp, vc) ->
                box(vc, pp, glowW, gy0, gy1, glow, true));
        } finally {
            pose.popPose();
        }
    }

    private static int withAlpha(final int argb, final float alpha) {
        int a = Mth.clamp((int) (((argb >>> 24) & 0xFF) * alpha), 0, 255);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static void box(final VertexConsumer vc, final PoseStack.Pose pose,
                            final float half, final float y0, final float y1, final int color, final boolean inverted) {
        float h = half;
        float[][] c = {
            {-h, y0, -h}, {h, y0, -h}, {h, y0, h}, {-h, y0, h},
            {-h, y1, -h}, {h, y1, -h}, {h, y1, h}, {-h, y1, h}
        };
        int[][] faces = {
            {3, 2, 6, 7},
            {1, 0, 4, 5},
            {2, 1, 5, 6},
            {0, 3, 7, 4},
            {4, 7, 6, 5},
            {0, 1, 2, 3}
        };
        for (int[] f : faces) {
            for (int i = 0; i < 4; i++) {
                float[] v = c[f[inverted ? 3 - i : i]];
                vc.addVertex(pose, v[0], v[1], v[2]).setColor(color);
            }
        }
    }
}
