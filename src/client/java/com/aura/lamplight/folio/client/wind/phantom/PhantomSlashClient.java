package com.aura.lamplight.folio.client.wind.phantom;

import com.aura.lamplight.folio.PhantomSlashPayload;
import com.aura.lamplight.folio.spell.PhantomPath;
import com.aura.lamplight.folio.spell.PhantomTimeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;

public final class PhantomSlashClient {
    private PhantomSlashClient() {}

    private static final class Phantom {
        final PhantomSlashPayload p;
        final long start;
        final Identifier skin;
        final boolean slim;
        final PhantomRig.Layers layers;
        int lastBeat = -1;
        Vec3 to;
        Vec3 lastTo;
        float yaw;

        Phantom(final PhantomSlashPayload p, final long start, final AbstractClientPlayer caster) {
            this.p = p;
            this.start = start;
            this.to = p.to();
            this.lastTo = p.to();
            this.yaw = p.yaw();
            PlayerSkin look = caster.getSkin();
            this.skin = look.body().texturePath();
            this.slim = look.model() == PlayerModelType.SLIM;
            this.layers = new PhantomRig.Layers(
                caster.isModelPartShown(PlayerModelPart.HAT),
                caster.isModelPartShown(PlayerModelPart.JACKET),
                caster.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE),
                caster.isModelPartShown(PlayerModelPart.LEFT_SLEEVE),
                caster.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG),
                caster.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG));
        }

        Vec3 feet(final float age) {
            return p.from().lerp(end(), PhantomRig.travelAt(age));
        }

        Vec3 end() {
            return lastTo.lerp(to, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        }

        void track(final ClientLevel level, final AbstractClientPlayer mover) {
            lastTo = to;
            Entity target = level.getEntity(p.targetId());
            if (target != null && target.isAlive() && target.position().distanceToSqr(p.from()) <= 400.0D) {
                to = PhantomPath.destination(level, mover, p.from(), target);
                yaw = PhantomPath.yaw(to, target.position(), yaw);
            }
        }
    }

    private static final List<Phantom> ACTIVE = new ArrayList<>();

    public static void init() {
        PhantomRenderTypes.init();
        ClientPlayNetworking.registerGlobalReceiver(PhantomSlashPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                ClientLevel level = context.client().level;
                if (level != null && level.getEntity(payload.casterId()) instanceof AbstractClientPlayer caster) {
                    long start = level.getGameTime() - (payload.followUp() ? PhantomTimeline.STRIKE : 0);
                    ACTIVE.add(new Phantom(payload, start, caster));
                }
            }));
        ClientTickEvents.END_CLIENT_TICK.register(PhantomSlashClient::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(PhantomSlashClient::collect);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());
    }

    private static void tick(final Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) {
            ACTIVE.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        long now = level.getGameTime();
        for (Iterator<Phantom> it = ACTIVE.iterator(); it.hasNext(); ) {
            Phantom phantom = it.next();
            int age = (int) (now - phantom.start);
            if (age < 0 || age > PhantomTimeline.END) {
                it.remove();
            } else if (age != phantom.lastBeat) {
                phantom.lastBeat = age;
                if (age <= PhantomTimeline.STRIKE && level.getEntity(phantom.p.casterId()) instanceof AbstractClientPlayer mover) {
                    phantom.track(level, mover);
                } else {
                    phantom.lastTo = phantom.to;
                }
                particles(level, phantom, age);
            }
        }
    }

    private static void particles(final ClientLevel level, final Phantom phantom, final int age) {
        Vec3 from = phantom.p.from();
        Vec3 to = phantom.to;
        double yaw = Math.toRadians(phantom.yaw);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));

        if (age == 0) {
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6.0D;
                Vec3 out = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
                Vec3 at = from.add(out.scale(1.1D)).add(0.0D, 0.2D + (i % 3) * 0.55D, 0.0D);
                level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, -out.x * 0.12D, 0.02D, -out.z * 0.12D);
            }
        }
        if (age == PhantomTimeline.FORMED) {
            level.addParticle(ParticleTypes.SMALL_GUST, from.x, from.y + 0.5D, from.z, 0.0D, 0.0D, 0.0D);
            for (int i = 0; i < 10; i++) {
                Vec3 v = forward.scale(-0.08D - i * 0.012D).add(right.scale((i % 5 - 2) * 0.05D));
                level.addParticle(ParticleTypes.CLOUD, from.x, from.y + 0.15D, from.z, v.x, 0.03D, v.z);
            }
        }
        if (age > PhantomTimeline.FORMED && age <= PhantomTimeline.ARRIVE) {
            Vec3 a = phantom.feet(age - 1);
            Vec3 b = phantom.feet(age);
            for (int i = 0; i < 3; i++) {
                Vec3 at = a.lerp(b, i / 3.0D);
                level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y + 0.1D, at.z, 0.0D, 0.02D, 0.0D);
                level.addParticle(ParticleTypes.CLOUD, at.x, at.y + 0.1D, at.z, -forward.x * 0.04D, 0.01D, -forward.z * 0.04D);
            }
        }
        if (age == PhantomTimeline.STRIKE && !phantom.p.followUp()) {
            double side = phantom.p.leftHanded() ? -1.0D : 1.0D;
            for (int i = 0; i <= 10; i++) {
                double a = Math.toRadians(110.0D - i * 22.0D);
                Vec3 rim = forward.scale(Math.cos(a)).add(right.scale(Math.sin(a) * side));
                Vec3 sweep = forward.scale(Math.sin(a)).subtract(right.scale(Math.cos(a) * side));
                Vec3 at = to.add(rim.scale(2.5D)).add(0.0D, 1.05D + Math.sin(a) * 1.1D, 0.0D);
                Vec3 v = sweep.scale(0.18D).add(rim.scale(0.08D));
                level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, v.x, 0.0D, v.z);
            }
        }
        if (!phantom.p.followUp() && age > PhantomTimeline.FADE && age < PhantomTimeline.END - 2) {
            for (int i = 0; i < 3; i++) {
                double x = to.x + (level.getRandom().nextDouble() - 0.5D) * 0.7D;
                double z = to.z + (level.getRandom().nextDouble() - 0.5D) * 0.7D;
                double y = to.y + level.getRandom().nextDouble() * 1.8D;
                level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z, 0.0D, 0.06D, 0.0D);
            }
        }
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

        for (Phantom ph : ACTIVE) {
            float age = now - ph.start + partial;
            if (age < 0.0F || age > PhantomTimeline.END) {
                continue;
            }
            float yaw = ph.yaw;
            boolean left = ph.p.leftHanded();
            PhantomRig.Pose stance = PhantomRig.poseAt(age);
            float dissolve = PhantomRig.dissolveAt(age);
            Vec3 feet = ph.feet(age);

            if (!ph.p.followUp()) {
                submit(collector, pose, camera, feet, 1, PhantomRenderTypes.figure(ph.skin),
                    sink -> PhantomRig.figure(sink, stance, yaw, ph.slim, left, ph.layers, dissolve, 0.0F));
                submit(collector, pose, camera, feet, 1, PhantomRenderTypes.BLADE,
                    sink -> PhantomRig.blade(sink, stance, yaw, ph.slim, left, dissolve * 0.9F));
                submit(collector, pose, camera, feet, 2, PhantomRenderTypes.SHELL,
                    sink -> PhantomRig.figure(sink, stance, yaw, ph.slim, left, ph.layers, dissolve, 1.1F));

                if (age > PhantomTimeline.FORMED && age < PhantomTimeline.STRIKE + 1) {
                    for (int echo = 1; echo <= 2; echo++) {
                        float past = age - echo * 1.1F;
                        Vec3 behind = ph.feet(past);
                        if (behind.distanceToSqr(feet) < 0.2D || behind.add(0.0D, 1.2D, 0.0D).distanceToSqr(camera.pos) < 6.25D) {
                            continue;
                        }
                        PhantomRig.Pose then = PhantomRig.poseAt(past);
                        float thin = echo == 1 ? 0.30F : 0.50F;
                        submit(collector, pose, camera, behind, 1, PhantomRenderTypes.figure(ph.skin),
                            sink -> PhantomRig.figure(sink, then, yaw, ph.slim, left, ph.layers, thin, 0.0F));
                    }
                }
            }

            float cut = age - PhantomTimeline.STRIKE;
            // The follow-up's cuts are steeper and linger, so the second lands across the first as an X.
            boolean cross = ph.p.followUp();
            if (cut >= 0.0F && cut < (cross ? 11.0F : 9.0F)) {
                float reveal = Math.min(1.0F, ((int) (cut * 2.0F) + 1) / 3.0F);
                float torn = Math.max(0.0F, Math.min(1.0F, (cut - (cross ? 5.0F : 3.0F)) / 6.0F));
                float roll = cross ? 45.0F : 27.0F;
                float height = cross ? 1.15F : 0.95F;
                submit(collector, pose, camera, ph.end(), 2, PhantomRenderTypes.SLASH,
                    sink -> PhantomRig.slash(sink, yaw, left, roll, height, reveal, torn));
            }
        }
    }

    private static void submit(
        final SubmitNodeCollector collector, final PoseStack pose, final CameraRenderState camera,
        final Vec3 at, final int order, final RenderType type, final Consumer<PhantomRig.Sink> geometry
    ) {
        pose.pushPose();
        pose.translate(at.x - camera.pos.x, at.y - camera.pos.y, at.z - camera.pos.z);
        collector.order(order).submitCustomGeometry(pose, type, (matrix, buffer) -> geometry.accept(sink(matrix, buffer)));
        pose.popPose();
    }

    private static PhantomRig.Sink sink(final PoseStack.Pose matrix, final VertexConsumer buffer) {
        return (x, y, z, u, v, mx, my, mz, r, g, b) -> buffer.addVertex(matrix, x, y, z)
            .setColor(channel(r), channel(g), channel(b), 255)
            .setUv(u, v)
            .setUv1(Math.round(mx * 8.0F), Math.round(my * 8.0F))
            .setUv2(Math.round(mz * 8.0F), 0)
            .setNormal(0.0F, 1.0F, 0.0F);
    }

    private static int channel(final float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
    }
}
