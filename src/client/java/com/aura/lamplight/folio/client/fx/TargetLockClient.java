package com.aura.lamplight.folio.client.fx;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.TargetLockPayload;
import com.aura.lamplight.folio.client.SpellbookClientState;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.item.SpellbookItem;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.spell.AimAssist;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellTargeting;
import com.aura.lamplight.folio.spell.TargetProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class TargetLockClient {
    private TargetLockClient() {}

    private static final Identifier TRIANGLE = Folio.id("textures/entity/target_lock_triangle.png");
    private static final float TEX_W = 5.0F;
    private static final float TEX_H = 3.0F;
    private static final float TRIANGLE_SCALE = 0.5F;
    private static final float SPIN_DEGREES_PER_TICK = 1.5F;

    private static final float LOCK_TICKS = 8.0F;
    private static final float FADE_TICKS = 4.0F;
    private static final int NOT_READY_GREY = 0x8A9099;
    private static final int FULL_BRIGHT = 0xF000F0;

    private static final class Lock {
        final int entityId;
        final long born;
        long lostAt = -1L;
        Fx.Palette palette = Fx.Palette.ARCANE;
        boolean ready = true;

        Lock(final int entityId, final long born) {
            this.entityId = entityId;
            this.born = born;
        }
    }

    private static @Nullable Lock lock;
    private static int reported = -1;

    private static void report(final int entityId) {
        if (entityId != reported && ClientPlayNetworking.canSend(TargetLockPayload.TYPE)) {
            ClientPlayNetworking.send(new TargetLockPayload(entityId));
            reported = entityId;
        }
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(TargetLockClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            lock = null;
            reported = -1;
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(TargetLockClient::collect);
    }

    private static void tick(final Minecraft mc) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            lock = null;
            return;
        }
        long now = level.getGameTime();

        LivingEntity target = null;
        Spell spell = null;
        if (mc.gui.screen() == null && !player.isSpectator() && SpellbookClientState.hasSpellbook()) {
            spell = SpellbookClientState.selectedSpell();
            SpellbookItem.Equipped book = SpellbookItem.findEquipped(player);
            if (spell != null && book != null) {
                TargetProfile profile = spell.targeting(SpellbookItem.levelAt(book.stack(), SpellbookClientState.selected()));
                if (profile != null) {
                    target = SpellTargeting.resolve(level, player, profile);
                    if (target != null && target.isInvisibleTo(player)) {
                        target = null;
                    }
                }
            }
        }

        report(target == null || spell == null ? -1 : target.getId());

        Lock current = lock;
        if (target == null || spell == null) {
            if (current != null) {
                if (current.lostAt < 0L) {
                    current.lostAt = now;
                } else if (now - current.lostAt >= FADE_TICKS) {
                    lock = null;
                }
            }
            return;
        }

        if (current == null || current.entityId != target.getId()) {
            current = new Lock(target.getId(), now);
            lock = current;
        }
        current.lostAt = -1L;
        current.palette = Fx.Palette.of(spell.school());
        current.ready = SpellbookClientState.cooldown(spell.id()) <= 0
            && FolioManaHandler.hasMana(player, spell.manaCost());
    }

    private static void collect(final LevelRenderContext ctx) {
        Lock current = lock;
        if (current == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        PoseStack pose = ctx.poseStack();
        SubmitNodeCollector collector = ctx.submitNodeCollector();
        CameraRenderState camera = ctx.levelState().cameraRenderState;
        if (level == null || player == null || pose == null || collector == null
            || camera == null || !camera.initialized || camera.pos == null) {
            return;
        }
        Entity entity = level.getEntity(current.entityId);
        if (entity == null || entity.isRemoved() || !entity.isAlive()) {
            return;
        }

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float now = level.getGameTime() + partial;
        float age = Math.max(0.0F, now - current.born);

        float visibility = 1.0F;
        if (current.lostAt >= 0L) {
            visibility = Mth.clamp(1.0F - (now - current.lostAt) / FADE_TICKS, 0.0F, 1.0F);
        }
        if (visibility <= 0.0F) {
            return;
        }

        int color = current.palette.primary();
        float alpha = visibility;
        if (!current.ready) {
            color = Fx.mix(color, NOT_READY_GREY, 0.6F);
            alpha *= 0.6F;
        }

        double dx = Mth.lerp(partial, entity.xo, entity.getX()) - entity.getX();
        double dy = Mth.lerp(partial, entity.yo, entity.getY()) - entity.getY();
        double dz = Mth.lerp(partial, entity.zo, entity.getZ()) - entity.getZ();
        Vec3 center = entity.getBoundingBox().move(dx, dy, dz).getCenter();
        double distance = player.getEyePosition(partial).distanceTo(center);

        double hitbox = Math.max(entity.getBbHeight(), entity.getBbWidth()) * 0.5D;
        float target = (float) Math.max(hitbox + AimAssist.margin(distance) + 0.15D, distance * 0.03D);
        float close = ease(Mth.clamp(age / LOCK_TICKS, 0.0F, 1.0F));
        float radius = target * (1.0F + (1.0F - close) * 0.8F);
        float pixel = Math.max(0.03F, target * 0.09F);

        float angle = -age * SPIN_DEGREES_PER_TICK + (1.0F - close) * 90.0F;
        int argb = Fx.argb(color, Mth.clamp(alpha * (0.85F + 0.15F * Mth.sin(age * 0.3F)), 0.0F, 1.0F));

        pose.pushPose();
        pose.translate((float) (center.x - camera.pos.x), (float) (center.y - camera.pos.y), (float) (center.z - camera.pos.z));
        pose.mulPose(camera.orientation);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        RenderType type = RenderTypes.entityTranslucentEmissive(TRIANGLE, false);
        float halfW = TEX_W * pixel * 0.5F * TRIANGLE_SCALE;
        float halfH = TEX_H * pixel * 0.5F * TRIANGLE_SCALE;
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 90.0F));
            // The arrowhead sits at the top of the reticle, its point facing the centre.
            float cy = radius;
            collector.order(1).submitCustomGeometry(pose, type, (pp, vc) -> quad(vc, pp, argb, halfW, halfH, cy));
            pose.popPose();
        }
        pose.popPose();
    }

    /** One textured rectangle centred on (0, cy), drawn from both sides so culling can't hide it. */
    private static void quad(final VertexConsumer vc, final PoseStack.Pose pp, final int color,
                             final float halfW, final float halfH, final float cy) {
        float top = cy + halfH;
        float bottom = cy - halfH;
        vertex(vc, pp, -halfW, top, 0.0F, 0.0F, 0.0F, 1.0F, color);
        vertex(vc, pp, -halfW, bottom, 0.0F, 0.0F, 1.0F, 1.0F, color);
        vertex(vc, pp, halfW, bottom, 0.0F, 1.0F, 1.0F, 1.0F, color);
        vertex(vc, pp, halfW, top, 0.0F, 1.0F, 0.0F, 1.0F, color);

        vertex(vc, pp, halfW, top, 0.0F, 1.0F, 0.0F, -1.0F, color);
        vertex(vc, pp, halfW, bottom, 0.0F, 1.0F, 1.0F, -1.0F, color);
        vertex(vc, pp, -halfW, bottom, 0.0F, 0.0F, 1.0F, -1.0F, color);
        vertex(vc, pp, -halfW, top, 0.0F, 0.0F, 0.0F, -1.0F, color);
    }

    private static void vertex(final VertexConsumer vc, final PoseStack.Pose pp, final float x, final float y,
                               final float z, final float u, final float v, final float nz, final int color) {
        vc.addVertex(pp, x, y, z)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(FULL_BRIGHT)
            .setNormal(pp, 0.0F, 0.0F, nz);
    }

    private static float ease(final float t) {
        float inv = 1.0F - t;
        return 1.0F - inv * inv * inv;
    }
}
