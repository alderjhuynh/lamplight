package com.aura.lamplight.folio.client.fx;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.fx.EntityFx;
import com.aura.lamplight.folio.fx.EntityFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class EntityFxClient {
    private EntityFxClient() {}

    private static final class Layer {
        final EntityFx.Kind kind;
        final String source;
        final long born;
        int argb;
        long expires;

        Layer(final EntityFx.Kind kind, final String source, final long born) {
            this.kind = kind;
            this.source = source;
            this.born = born;
        }
    }

    private static final Map<Integer, List<Layer>> LAYERS = new HashMap<>();

    private static final Identifier CHAIN_TEXTURE = Folio.id("textures/entity/holy_chain.png");
    private static final float TILE = 0.64F;
    private static final float SPIN_DEGREES_PER_TICK = 1.8F;
    private static final float TILT_DEGREES = 0F;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(EntityFxPayload.TYPE, (payload, context) ->
            context.client().execute(() -> receive(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> LAYERS.clear());
        LevelRenderEvents.COLLECT_SUBMITS.register(EntityFxClient::collect);
    }

    private static void receive(final EntityFxPayload p) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        EntityFx.Kind kind = EntityFx.Kind.byOrdinal(p.kind());
        List<Layer> list = LAYERS.computeIfAbsent(p.entityId(), id -> new ArrayList<>());
        Layer existing = null;
        for (Layer l : list) {
            if (l.kind == kind && l.source.equals(p.source())) {
                existing = l;
                break;
            }
        }
        if (p.ticks() <= 0) {
            if (existing != null) {
                list.remove(existing);
            }
            if (list.isEmpty()) {
                LAYERS.remove(p.entityId());
            }
            return;
        }
        long now = level.getGameTime();
        if (existing == null) {
            existing = new Layer(kind, p.source(), now);
            list.add(existing);
        }
        existing.argb = p.argb();
        existing.expires = now + p.ticks() + 2;
    }

    private static List<Layer> live(final int entityId) {
        List<Layer> list = LAYERS.get(entityId);
        ClientLevel level = Minecraft.getInstance().level;
        if (list == null || level == null) {
            return List.of();
        }
        long now = level.getGameTime();
        list.removeIf(l -> l.expires <= now);
        if (list.isEmpty()) {
            LAYERS.remove(entityId);
            return List.of();
        }
        return list;
    }

    public static boolean has(final int entityId, final EntityFx.Kind kind) {
        if (LAYERS.isEmpty()) {
            return false;
        }
        for (Layer l : live(entityId)) {
            if (l.kind == kind) {
                return true;
            }
        }
        return false;
    }

    private static long lastOutlineNanos = Long.MIN_VALUE;

    public static boolean sketchOutlineActive() {
        return lastOutlineNanos != Long.MIN_VALUE && System.nanoTime() - lastOutlineNanos < 250_000_000L;
    }

    public static int outlineColorFor(final LivingEntity entity) {
        if (LAYERS.isEmpty()) {
            return 0;
        }
        int argb = 0;
        for (Layer l : live(entity.getId())) {
            if (l.kind == EntityFx.Kind.OUTLINE) {
                argb = l.argb;
            }
        }
        if (argb == 0 || entity.isInvisible()) {
            return 0;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player != entity && !mc.player.hasLineOfSight(entity)) {
            return 0;
        }
        lastOutlineNanos = System.nanoTime();
        return 0xFF000000 | (argb & 0xFCFCFC) | 0x010201;
    }

    private static void collect(final LevelRenderContext ctx) {
        if (LAYERS.isEmpty()) {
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
        for (Integer id : new ArrayList<>(LAYERS.keySet())) {
            Entity entity = level.getEntity(id);
            if (entity == null || entity.isRemoved()) {
                continue;
            }
            for (Layer layer : live(id)) {
                if (layer.kind == EntityFx.Kind.CHAINS) {
                    drawChains(layer, entity, (now - layer.born) + partial, partial, pose, collector, camera);
                }
            }
        }
    }

    private static void drawChains(final Layer layer, final Entity entity, final float age, final float partial,
                                   final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
        double x = Mth.lerp(partial, entity.xo, entity.getX());
        double y = Mth.lerp(partial, entity.yo, entity.getY());
        double z = Mth.lerp(partial, entity.zo, entity.getZ());

        float appear = Mth.clamp(age / 8.0F, 0.0F, 1.0F);
        appear = 1.0F - (1.0F - appear) * (1.0F - appear) * (1.0F - appear);
        float half = Math.max(entity.getBbWidth() * 0.5F + 0.5F, 0.8F) * (1.0F + (1.0F - appear) * 0.9F);
        float bob = Mth.sin(age * 0.12F) * 0.04F;
        int alpha = Math.round(255.0F * appear);

        pose.pushPose();
        pose.translate((float) (x - camera.pos.x), (float) (y + entity.getBbHeight() * 0.5D + bob - camera.pos.y), (float) (z - camera.pos.z));
        pose.mulPose(Axis.YP.rotationDegrees(age * SPIN_DEGREES_PER_TICK));
        pose.mulPose(Axis.XP.rotationDegrees(TILT_DEGREES));
        RenderType type = RenderTypes.entityTranslucentEmissive(CHAIN_TEXTURE);
        collector.order(1).submitCustomGeometry(pose, type, (pp, vc) -> {
            float[][] corner = {{-half, -half}, {half, -half}, {half, half}, {-half, half}};
            for (int i = 0; i < 4; i++) {
                float[] a = corner[i];
                float[] b = corner[(i + 1) % 4];
                edge(vc, pp, a[0], a[1], b[0], b[1], alpha);
            }
        });
        pose.popPose();
    }

    private static void edge(final VertexConsumer vc, final PoseStack.Pose pp,
                             final float ax, final float az, final float bx, final float bz, final int alpha) {
        float dx = bx - ax;
        float dz = bz - az;
        float len = Mth.sqrt(dx * dx + dz * dz);
        float ux = dx / len;
        float uz = dz / len;
        float nx = uz;
        float nz = -ux;
        float h = TILE * 0.5F;
        float u1 = len / TILE;
        int color = (alpha << 24) | 0xFFFFFF;

        quad(vc, pp, ax, -h, az, bx, -h, bz, bx, h, bz, ax, h, az, u1, nx, 0.0F, nz, color);
    }

    private static void quad(final VertexConsumer vc, final PoseStack.Pose pp,
                             final float x0, final float y0, final float z0, final float x1, final float y1, final float z1,
                             final float x2, final float y2, final float z2, final float x3, final float y3, final float z3,
                             final float u1, final float nx, final float ny, final float nz, final int color) {
        vertex(vc, pp, x0, y0, z0, 0.0F, 1.0F, nx, ny, nz, color);
        vertex(vc, pp, x1, y1, z1, u1, 1.0F, nx, ny, nz, color);
        vertex(vc, pp, x2, y2, z2, u1, 0.0F, nx, ny, nz, color);
        vertex(vc, pp, x3, y3, z3, 0.0F, 0.0F, nx, ny, nz, color);

        vertex(vc, pp, x3, y3, z3, 0.0F, 0.0F, -nx, -ny, -nz, color);
        vertex(vc, pp, x2, y2, z2, u1, 0.0F, -nx, -ny, -nz, color);
        vertex(vc, pp, x1, y1, z1, u1, 1.0F, -nx, -ny, -nz, color);
        vertex(vc, pp, x0, y0, z0, 0.0F, 1.0F, -nx, -ny, -nz, color);
    }

    private static void vertex(final VertexConsumer vc, final PoseStack.Pose pp, final float x, final float y, final float z,
                               final float u, final float v, final float nx, final float ny, final float nz, final int color) {
        vc.addVertex(pp, x, y, z)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xF000F0)
            .setNormal(pp, nx, ny, nz);
    }
}
