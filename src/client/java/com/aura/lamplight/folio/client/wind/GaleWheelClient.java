package com.aura.lamplight.folio.client.wind;

import com.aura.lamplight.client.mixin.ambrosia.stations.ItemStackRenderStateAccessor;
import com.aura.lamplight.folio.GaleWheelPayload;
import com.aura.lamplight.folio.spell.GaleWheelAim;
import com.aura.lamplight.folio.spell.GaleWheelGeometry;
import com.aura.lamplight.puppeteer.fpanims.CastPoses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GaleWheelClient {
    private GaleWheelClient() {}

    private static final float ITEM_SCALE_PER_RADIUS = 1.35F;
    private static final float ITEM_SCALE = 1.0F;
    private static final float FIRST_PERSON_SCALE = 0.8F;
    private static final double FIRST_PERSON_DROP = 0.2D;
    private static final float TIP_ANGLE = 135.0F;

    private static final class Wheel {
        long start;
        long expires;
        int spellLevel;
    }

    private static final Map<Integer, Wheel> WHEELS = new HashMap<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(GaleWheelPayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(context.client(), payload)));
        ClientTickEvents.END_CLIENT_TICK.register(GaleWheelClient::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(GaleWheelClient::collect);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> WHEELS.clear());
    }

    public static boolean isSpinning(final int entityId) {
        return WHEELS.containsKey(entityId);
    }

    private static void apply(final Minecraft mc, final GaleWheelPayload payload) {
        if (mc.level == null) {
            return;
        }
        if (payload.ticks() <= 0) {
            WHEELS.remove(payload.entityId());
            return;
        }
        long now = mc.level.getGameTime();
        Wheel wheel = WHEELS.computeIfAbsent(payload.entityId(), id -> {
            Wheel fresh = new Wheel();
            fresh.start = now;
            return fresh;
        });
        wheel.expires = now + payload.ticks();
        wheel.spellLevel = payload.spellLevel();
    }

    private static boolean firstPerson(final Minecraft mc, final Player player) {
        return player == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static GaleWheelAim aim(final Minecraft mc, final Player player, final float partial) {
        GaleWheelAim aim = GaleWheelAim.of(player, partial);
        return firstPerson(mc, player)
            ? new GaleWheelAim(aim.center().add(0.0D, -FIRST_PERSON_DROP, 0.0D), aim.axis())
            : aim;
    }

    private static Quaternionf facing(final Vec3 axis) {
        float yaw = (float) Mth.atan2(-axis.x, axis.z);
        float pitch = (float) -Math.asin(Mth.clamp(axis.y, -1.0D, 1.0D));
        return new Quaternionf().rotationY(-yaw).rotateX(pitch);
    }

    private static void tick(final Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) {
            WHEELS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        long now = level.getGameTime();
        WHEELS.entrySet().removeIf(entry -> entry.getValue().expires <= now
            || !(level.getEntity(entry.getKey()) instanceof Player));

        for (Map.Entry<Integer, Wheel> entry : WHEELS.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof Player player) || now % 2L != 0L) {
                continue;
            }
            GaleWheelAim aim = aim(mc, player, 1.0F);
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            Quaternionf q = facing(aim.axis());
            Vector3f out = q.transform(new Vector3f((float) Math.cos(angle), (float) Math.sin(angle), 0.0F));
            Vector3f along = q.transform(new Vector3f((float) -Math.sin(angle), (float) Math.cos(angle), 0.0F));
            double radius = GaleWheelGeometry.radius(entry.getValue().spellLevel);
            Vec3 at = aim.center().add(out.x * radius, out.y * radius, out.z * radius);
            level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, along.x * 0.18D, along.y * 0.18D, along.z * 0.18D);
        }
    }

    private static void collect(final LevelRenderContext ctx) {
        if (WHEELS.isEmpty()) {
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
        WindMesh mesh = new WindMesh(camera.pos);

        for (Map.Entry<Integer, Wheel> entry : WHEELS.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof Player player)) {
                continue;
            }
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) {
                continue;
            }
            Wheel wheel = entry.getValue();
            float age = Math.max(0.0F, level.getGameTime() - wheel.start + partial);
            float grow = Mth.clamp(age / GaleWheelGeometry.SPIN_UP_TICKS, 0.0F, 1.0F);
            float spin = age * GaleWheelGeometry.DEGREES_PER_TICK;
            boolean own = firstPerson(mc, player);
            float shrink = own ? FIRST_PERSON_SCALE : 1.0F;
            double radius = GaleWheelGeometry.radius(wheel.spellLevel) * shrink;

            GaleWheelAim aim = aim(mc, player, partial);
            Vec3 hand = player.getEyePosition(partial).add(aim.axis().scale(0.6D)).add(0.0D, -0.5D, 0.0D);
            Vec3 center = hand.lerp(aim.center(), grow);
            Quaternionf q = facing(aim.axis());

            BlockPos pos = BlockPos.containing(center);
            int light = LightCoordsUtil.pack(
                level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
            ItemStackRenderState item = new ItemStackRenderState();
            ItemDisplayContext context = player.getMainArm() == HumanoidArm.LEFT
                ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            mc.getItemModelResolver().updateForTopItem(item, stack, context, level, player, player.getId());
            ItemStackRenderStateAccessor layers = (ItemStackRenderStateAccessor) item;
            for (int i = 0; i < layers.stations$layerCount(); i++) {
                layers.stations$layers()[i].setItemTransform(ItemTransform.NO_TRANSFORM);
            }

            float scale = (float) radius * ITEM_SCALE_PER_RADIUS * ITEM_SCALE * (0.5F + 0.5F * grow);
            pose.pushPose();
            pose.translate(center.x - camera.pos.x, center.y - camera.pos.y, center.z - camera.pos.z);
            pose.mulPose(q);
            pose.mulPose(Axis.ZP.rotationDegrees(spin));
            pose.scale(scale, scale, scale);
            item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();

            if (grow >= 1.0F) {
                trail(mesh, center, q, radius, spin + TIP_ANGLE, 150.0F, 0.11D, 0.13F);
                trail(mesh, center, q, radius * 0.72D, spin + TIP_ANGLE + 180.0F, 110.0F, 0.07D, 0.61F);
            }
        }

        if (!mesh.isEmpty()) {
            collector.order(1).submitCustomGeometry(pose, WindRenderTypes.RIBBON, mesh::emit);
        }
    }

    private static void trail(
        final WindMesh mesh, final Vec3 center, final Quaternionf facing, final double radius,
        final float head, final float sweep, final double halfWidth, final float seed
    ) {
        int steps = 16;
        List<Vec3> points = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            float angle = (head - sweep + sweep * i / steps) * Mth.DEG_TO_RAD;
            Vector3f p = facing.transform(new Vector3f(Mth.cos(angle), Mth.sin(angle), 0.0F)).mul((float) radius);
            points.add(center.add(p.x, p.y, p.z));
        }
        mesh.ribbon(points, halfWidth, true, seed, 0.0F, false);
    }

    public static boolean poseFirstPersonArm(final PoseStack pose, final Player player, final HumanoidArm arm, final float partial) {
        Wheel wheel = WHEELS.get(player.getId());
        if (wheel == null) {
            return false;
        }
        float age = Math.max(0.0F, player.level().getGameTime() - wheel.start + partial);
        float in = Mth.clamp(age / GaleWheelGeometry.SPIN_UP_TICKS, 0.0F, 1.0F);
        float turn = age * GaleWheelGeometry.DEGREES_PER_TICK * Mth.DEG_TO_RAD;
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        double[] shoulder = CastPoses.REST_SHOULDER;
        double[] rest = CastPoses.REST_DIR;
        Vector3f restDir = new Vector3f((float) rest[0] * side, (float) rest[1], (float) rest[2]).normalize();
        Vector3f out = new Vector3f(
            (-0.14F + 0.09F * Mth.cos(turn)) * side, 0.40F + 0.09F * Mth.sin(turn), -0.9F).normalize();
        Vector3f dir = new Vector3f(restDir).lerp(out, in).normalize();

        pose.translate(
            Mth.lerp(in, (float) shoulder[0], 0.42F) * side,
            Mth.lerp(in, (float) shoulder[1], -0.63F),
            Mth.lerp(in, (float) shoulder[2], -0.80F));
        pose.mulPose(new Quaternionf().rotationTo(restDir, dir));
        pose.translate((float) -shoulder[0] * side, (float) -shoulder[1], (float) -shoulder[2]);
        return true;
    }
}
