package com.aura.lamplight.folio.client.fx;

import com.aura.lamplight.folio.fx.LightningArcFx;
import com.aura.lamplight.folio.fx.LightningArcMesh;
import com.aura.lamplight.folio.fx.LightningArcPath;
import com.aura.lamplight.folio.fx.LightningArcPayload;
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

public final class LightningArcs {
    private LightningArcs() {}

    private static final int RE_ROLL_TICKS = 5;

    private static final class Active {
        final LightningArcPayload p;
        final long start;
        final long seed;
        final float seed01;
        final double[] from;
        final double[] to;
        int frame = -1;
        LightningArcPath.Arc arc;

        Active(final LightningArcPayload p, final long start) {
            this.p = p;
            this.start = start;
            this.seed = p.seed();
            this.seed01 = (Math.floorMod(p.seed(), 251)) / 250.0F;
            this.from = new double[] {p.fromX(), p.fromY(), p.fromZ()};
            this.to = new double[] {p.toX(), p.toY(), p.toZ()};
        }
    }

    private static final List<Active> ACTIVE = new ArrayList<>();

    public static void init() {
        LightningArcRenderTypes.init();
        ClientPlayNetworking.registerGlobalReceiver(LightningArcPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                ClientLevel level = context.client().level;
                if (level != null) {
                    ACTIVE.add(new Active(payload, level.getGameTime()));
                }
            }));
        LevelRenderEvents.COLLECT_SUBMITS.register(LightningArcs::collect);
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
        long now = level.getGameTime();
        double[] cam = {camera.pos.x, camera.pos.y, camera.pos.z};

        ACTIVE.removeIf(a -> now - a.start > LightningArcFx.LIFE_TICKS);
        for (Active a : ACTIVE) {
            draw(a, (int) (now - a.start), cam, pose, collector);
        }
    }

    private static void draw(final Active a, final int age, final double[] camera,
                             final PoseStack pose, final SubmitNodeCollector collector) {
        int frame = age / RE_ROLL_TICKS;
        if (frame != a.frame || a.arc == null) {
            a.frame = frame;
            a.arc = LightningArcPath.generate(a.seed, frame, a.from, a.to);
        }
        float life01 = Mth.clamp((age + 0.5F) / LightningArcFx.LIFE_TICKS, 0.0F, 1.0F);
        double halfWidth = a.p.width() * LightningArcFx.HALF_WIDTH_PER_WIDTH;

        float[] halo = LightningArcMesh.build(a.arc, halfWidth, LightningArcMesh.GLOW_SCALE, camera, a.seed01, life01);
        float[] body = LightningArcMesh.build(a.arc, halfWidth, 1.0D, camera, a.seed01, life01);

        collector.order(1).submitCustomGeometry(pose, LightningArcRenderTypes.GLOW, (pp, vc) -> emit(vc, pp, halo));
        collector.order(2).submitCustomGeometry(pose, LightningArcRenderTypes.BODY, (pp, vc) -> emit(vc, pp, body));
    }

    private static void emit(final VertexConsumer vc, final PoseStack.Pose pose, final float[] mesh) {
        int stride = LightningArcMesh.STRIDE;
        for (int i = 0; i < mesh.length; i += stride) {
            int color = (byte01(mesh[i + 8]) << 24) | (byte01(mesh[i + 5]) << 16)
                | (byte01(mesh[i + 6]) << 8) | byte01(mesh[i + 7]);
            vc.addVertex(pose, mesh[i], mesh[i + 1], mesh[i + 2]).setUv(mesh[i + 3], mesh[i + 4]).setColor(color);
        }
    }

    private static int byte01(final float v) {
        return Mth.clamp((int) (v * 255.0F + 0.5F), 0, 255);
    }
}
