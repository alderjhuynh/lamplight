package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.BloodArtPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class BloodArtClient {
    private BloodArtClient() {}

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final class Effect {
        final int entityId;
        final int kind;
        final Vec3 a;
        final Vec3 b;
        final long born;
        final int life;

        Effect(final int entityId, final int kind, final Vec3 a, final Vec3 b, final int life) {
            this.entityId = entityId;
            this.kind = kind;
            this.a = a;
            this.b = b;
            this.born = ticks;
            this.life = life;
        }
    }

    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static long ticks;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(BloodArtPayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> EFFECTS.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ticks++;
            EFFECTS.removeIf(e -> ticks - e.born > e.life);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(BloodArtClient::collect);
    }

    private static void apply(final BloodArtPayload p) {
        int id = p.entityId();
        switch (p.kind()) {
            case BloodArtPayload.DASH -> {
                CrimsonStepClient.markStepping(id);
                var player = Minecraft.getInstance().player;
                if (player != null && player.getId() == id && p.ticks() >= 0) {
                    CrimsonStepClient.face(p.ticks());
                }
            }
            case BloodArtPayload.SWEEP -> EFFECTS.add(new Effect(id, p.kind(), p.a(), p.b(), 18));
            case BloodArtPayload.GHOST -> CrimsonStepClient.addGhost(id, p.a(), p.ticks());
            default -> { }
        }
    }


    private static void collect(final LevelRenderContext ctx) {
        if (EFFECTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.poseStack();
        var camera = ctx.levelState().cameraRenderState;
        if (pose == null || camera == null || !camera.initialized || mc.level == null) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 origin = camera.pos;
        for (Effect e : EFFECTS) {
            float age = ticks - e.born + partial;
            Entity entity = mc.level.getEntity(e.entityId);
            ctx.submitNodeCollector().order(1).submitCustomGeometry(pose, CrimsonStepRenderTypes.TRAIL,
                (pp, vc) -> draw(new Brush(vc, pp, false), e, entity, age, partial, origin));
            ctx.submitNodeCollector().order(2).submitCustomGeometry(pose, CrimsonStepRenderTypes.HOT,
                (pp, vc) -> draw(new Brush(vc, pp, true), e, entity, age, partial, origin));
        }
    }

    private static void draw(final Brush brush, final Effect e, final Entity entity, final float age,
                             final float partial, final Vec3 camera) {
        switch (e.kind) {
            case BloodArtPayload.SWEEP -> sweep(brush, e.a.subtract(camera), e.b, age, e.life);
            default -> { }
        }
    }

    private static void sweep(final Brush brush, final Vec3 centre, final Vec3 forward, final float age, final int life) {
        Vec3 right = forward.cross(UP);
        double head = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
        head = 1.0D - Math.pow(1.0D - head, 2.0D);
        double tail = Mth.clamp((age - 3.0F) / 7.0F, 0.0F, 1.0F);
        float dissolve = Mth.clamp((age - 7.0F) / (life - 7.0F), 0.0F, 1.0F);
        double from = Math.toRadians(-160.0D);
        double to = Math.toRadians(150.0D);

        if (head - tail > 0.02D) {
            double span = head - tail;
            if (brush.hot) {
                arc(brush, centre, forward, right, 3.7D, from, to, tail, span, 0.95D, dissolve, 11, 1.0F);
                arc(brush, centre.add(0.0D, 0.3D, 0.0D), forward, right, 2.9D, from, to, tail, span, 0.35D, dissolve, 87, 0.5F);
            } else {
                arc(brush, centre.add(0.0D, -0.08D, 0.0D), forward, right, 4.2D, from, to, tail, span, 1.3D, dissolve, 5, 1.0F);
            }
        }
        if (!brush.hot && head > 0.02D) {
            float linger = Mth.clamp((age - 8.0F) / (life - 8.0F), 0.0F, 1.0F);
            arc(brush, centre.add(0.0D, -0.5D, 0.0D), forward, right, 4.5D, from, to, 0.0D, head, 0.09D, linger, 41, 1.0F);
        }
    }

    private static void arc(final Brush brush, final Vec3 centre, final Vec3 forward, final Vec3 right,
                            final double radius, final double from, final double to, final double start,
                            final double span, final double width, final float dissolve, final int seed, final float heat) {
        DoubleFunction<Vec3> radial = t -> {
            double angle = Mth.lerp(start + span * t, from, to);
            return forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
        };
        brush.strip(t -> {
                double angle = Mth.lerp(start + span * t, from, to);
                return centre.add(radial.apply(t).scale(radius)).add(0.0D, Math.sin(angle) * 0.6D, 0.0D);
            },
            radial, width, radius * (to - from) * span, 32, dissolve, seed, heat, 0.0F);
    }

    private record Brush(VertexConsumer vc, PoseStack.Pose pose, boolean hot) {
        void strip(final DoubleFunction<Vec3> path, final DoubleFunction<Vec3> across, final double halfWidth,
                   final double length, final int segments, final float dissolve, final int seed, final float heat,
                   final float blunt) {
            for (int i = 0; i < segments; i++) {
                double t0 = i / (double) segments;
                double t1 = (i + 1) / (double) segments;
                vertex(path, across, t0, -1.0F, halfWidth, length, dissolve, seed, heat, blunt);
                vertex(path, across, t0, 1.0F, halfWidth, length, dissolve, seed, heat, blunt);
                vertex(path, across, t1, 1.0F, halfWidth, length, dissolve, seed, heat, blunt);
                vertex(path, across, t1, -1.0F, halfWidth, length, dissolve, seed, heat, blunt);
            }
        }

        private void vertex(final DoubleFunction<Vec3> path, final DoubleFunction<Vec3> across, final double t,
                            final float v, final double halfWidth, final double length, final float dissolve,
                            final int seed, final float heat, final float blunt) {
            double taper = Mth.lerp(blunt, Math.sqrt(Math.max(0.0D, Math.sin(Math.PI * t))), 1.0D);
            Vec3 p = path.apply(t).add(across.apply(t).scale(halfWidth * taper * v));
            float near = Mth.clamp((float) (p.length() - 0.5D) / 1.8F, 0.15F, 1.0F);
            var out = vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setUv((float) (t * length), v);
            if (hot) {
                out.setColor(heat, dissolve, (seed & 63) / 63.0F, near);
            } else {
                out.setColor((seed & 255) / 255.0F, dissolve, (float) t, near);
            }
        }
    }
}
