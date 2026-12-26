package com.aura.lamplight.folio.client.claws;

import com.aura.lamplight.folio.ClawSlashPayload;
import com.aura.lamplight.folio.fx.ClawArc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ClawSlashes {
    private ClawSlashes() {}

    private static final float LIFE_TICKS = 7.0F;
    private static final float FINISHER_LIFE_TICKS = 10.0F;
    private static final int SEGMENTS = 24;

    private record Active(ClawSlashPayload p, long start, float seed) {
        float life() {
            return p.step() == ClawArc.FINISHER ? FINISHER_LIFE_TICKS : LIFE_TICKS;
        }
    }

    private static final List<Active> ACTIVE = new ArrayList<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ClawSlashPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                ClientLevel level = context.client().level;
                if (level == null) {
                    return;
                }
                ACTIVE.add(new Active(payload, level.getGameTime(), level.getRandom().nextFloat()));
                if (context.client().player != null && context.client().player.getId() == payload.entityId()) {
                    ClawFirstPerson.swipe(payload.step(), payload.mirrored());
                }
            }));
        LevelRenderEvents.COLLECT_SUBMITS.register(ClawSlashes::collect);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());
    }

    private static void collect(final LevelRenderContext ctx) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        PoseStack poseStack = ctx.poseStack();
        SubmitNodeCollector collector = ctx.submitNodeCollector();
        CameraRenderState camera = ctx.levelState().cameraRenderState;
        if (level == null || poseStack == null || collector == null || camera == null || !camera.initialized || camera.pos == null) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long now = level.getGameTime();
        ACTIVE.removeIf(a -> now - a.start > a.life() || now < a.start);

        for (Active a : ACTIVE) {
            Entity entity = level.getEntity(a.p.entityId());
            if (entity == null) {
                continue;
            }
            float age = Mth.clamp((now - a.start + partial) / a.life(), 0.0F, 1.0F);
            Vec3 origin = entity.getPosition(partial).add(0.0D, entity.getEyeHeight() - 0.35D, 0.0D).subtract(camera.pos);
            boolean finisher = a.p.step() == ClawArc.FINISHER;
            float width = finisher ? 0.155F : 0.12F;
            int first = (a.p.step() == 1) != a.p.mirrored() ? -1 : 1;
            for (int side : finisher ? new int[] {1, -1} : new int[] {first}) {
                for (int claw = 0; claw < ClawArc.CLAWS; claw++) {
                    float[] mesh = ribbon(origin, a.p, finisher, side, claw, width);
                    int color = (byte01((a.seed + claw * 0.31F + side * 0.17F + 1.0F) % 1.0F) << 16)
                        | (byte01(age) << 8) | 0xFF000000;
                    collector.order(1).submitCustomGeometry(poseStack, ClawRenderTypes.SLASH,
                        (pose, vc) -> emit(vc, pose, mesh, color, 1.0F));
                    float[] halo = ribbon(origin, a.p, finisher, side, claw, width * 1.7F);
                    collector.order(2).submitCustomGeometry(poseStack, ClawRenderTypes.SLASH_GLOW,
                        (pose, vc) -> emit(vc, pose, halo, color, 1.0F));
                }
            }
        }
    }

    private static float[] ribbon(final Vec3 origin, final ClawSlashPayload p, final boolean finisher,
                                  final int side, final int claw, final float halfWidth) {
        float[] out = new float[(SEGMENTS + 1) * 6];
        Vec3 forward = Vec3.directionFromRotation(p.pitch(), p.yaw());
        Vec3 up = Vec3.directionFromRotation(0.0F, p.yaw() + 90.0F).cross(forward).normalize();
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = i / (double) SEGMENTS;
            Vec3 at = ClawArc.point(origin, p.yaw(), p.pitch(), finisher, side, claw, t);
            Vec3 ahead = ClawArc.point(origin, p.yaw(), p.pitch(), finisher, side, claw, t + 0.02D);
            Vec3 tangent = ahead.subtract(at).normalize();
            Vec3 toward = tangent.cross(forward).normalize();
            Vec3 outward = at.subtract(origin).normalize();
            if (toward.dot(up) < 0.0D) {
                toward = toward.scale(-1.0D);
            }
            Vec3 across = toward.add(outward.scale(0.6D)).normalize().scale(halfWidth);
            Vec3 back = at.subtract(across);
            Vec3 edge = at.add(across);
            out[i * 6] = (float) back.x;
            out[i * 6 + 1] = (float) back.y;
            out[i * 6 + 2] = (float) back.z;
            out[i * 6 + 3] = (float) edge.x;
            out[i * 6 + 4] = (float) edge.y;
            out[i * 6 + 5] = (float) edge.z;
        }
        return out;
    }

    private static void emit(final VertexConsumer vc, final PoseStack.Pose pose, final float[] mesh,
                             final int color, final float vScale) {
        for (int i = 0; i < SEGMENTS; i++) {
            float u0 = i / (float) SEGMENTS;
            float u1 = (i + 1) / (float) SEGMENTS;
            int a = i * 6;
            int b = a + 6;
            vc.addVertex(pose, mesh[a], mesh[a + 1], mesh[a + 2]).setUv(u0, -vScale).setColor(color);
            vc.addVertex(pose, mesh[b], mesh[b + 1], mesh[b + 2]).setUv(u1, -vScale).setColor(color);
            vc.addVertex(pose, mesh[b + 3], mesh[b + 4], mesh[b + 5]).setUv(u1, vScale).setColor(color);
            vc.addVertex(pose, mesh[a + 3], mesh[a + 4], mesh[a + 5]).setUv(u0, vScale).setColor(color);
        }
    }

    private static int byte01(final float v) {
        return Mth.clamp((int) (v * 255.0F + 0.5F), 0, 255);
    }
}
