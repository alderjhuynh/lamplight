package com.aura.lamplight.folio.client.wind;

import com.aura.lamplight.folio.slipstream.SlipstreamEventPayload;
import com.aura.lamplight.folio.slipstream.SlipstreamStatePayload;
import com.aura.lamplight.folio.slipstream.Windbow;
import com.aura.lamplight.folio.slipstream.WindbowPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SlipstreamClient {
    private SlipstreamClient() {}

    private static final int CAST_TICKS = 24;
    private static final int RELEASE_TICKS = 10;
    private static final int TRAIL_POINTS = 9;
    private static final int TRAIL_MAX_AGE = 60;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final class Wielder {
        long expires;
        long drawStart = -1L;
    }

    private record Burst(int entityId, long start) {}

    private record Release(Vec3 origin, Vec3 aim, long start) {}

    private static final class Trail {
        final int entityId;
        final long start;
        final Deque<Vec3> points = new ArrayDeque<>();
        boolean seen;

        Trail(final int entityId, final long start) {
            this.entityId = entityId;
            this.start = start;
        }
    }

    private static final Map<Integer, Wielder> WIELDERS = new HashMap<>();
    private static final List<Burst> CASTS = new ArrayList<>();
    private static final List<Release> RELEASES = new ArrayList<>();
    private static final List<Trail> TRAILS = new ArrayList<>();
    private static boolean drawing;

    public static void init() {
        WindRenderTypes.init();
        ClientPlayNetworking.registerGlobalReceiver(SlipstreamStatePayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(SlipstreamEventPayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(context.client(), payload)));
        ClientTickEvents.END_CLIENT_TICK.register(SlipstreamClient::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(SlipstreamClient::collect);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
    }

    private static void clear() {
        WIELDERS.clear();
        CASTS.clear();
        RELEASES.clear();
        TRAILS.clear();
        drawing = false;
    }

    private static void apply(final Minecraft mc, final SlipstreamStatePayload payload) {
        if (mc.level == null) {
            return;
        }
        if (payload.remainingTicks() <= 0) {
            WIELDERS.remove(payload.entityId());
            return;
        }
        long now = mc.level.getGameTime();
        Wielder wielder = WIELDERS.computeIfAbsent(payload.entityId(), id -> new Wielder());
        wielder.expires = now + payload.remainingTicks();
        if (payload.drawTicks() < 0) {
            wielder.drawStart = -1L;
        } else if (wielder.drawStart < 0L) {
            wielder.drawStart = now - payload.drawTicks();
        }
    }

    private static void apply(final Minecraft mc, final SlipstreamEventPayload payload) {
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        if (payload.kind() == SlipstreamEventPayload.TRAIL) {
            TRAILS.add(new Trail(payload.entityId(), now));
            return;
        }
        Entity entity = level.getEntity(payload.entityId());
        if (entity == null) {
            return;
        }
        if (payload.kind() == SlipstreamEventPayload.CAST) {
            CASTS.add(new Burst(payload.entityId(), now));
            Vec3 feet = entity.position();
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8.0D;
                level.addParticle(ParticleTypes.CLOUD, feet.x + Math.cos(a) * 0.4D, feet.y + 0.1D, feet.z + Math.sin(a) * 0.4D,
                    Math.cos(a) * 0.14D, 0.01D, Math.sin(a) * 0.14D);
            }
            level.addParticle(ParticleTypes.GUST, feet.x, feet.y + 1.0D, feet.z, 0.0D, 0.0D, 0.0D);
            return;
        }
        Vec3 aim = entity.getViewVector(1.0F);
        Vec3 muzzle = entity.getEyePosition().add(aim.scale(0.9D)).add(0.0D, -0.2D, 0.0D);
        RELEASES.add(new Release(muzzle, aim, now));
        level.addParticle(ParticleTypes.SMALL_GUST, muzzle.x, muzzle.y, muzzle.z, 0.0D, 0.0D, 0.0D);
        for (int i = 0; i < 6; i++) {
            Vec3 v = aim.scale(0.2D + i * 0.05D);
            level.addParticle(ParticleTypes.CLOUD, muzzle.x, muzzle.y, muzzle.z, v.x, v.y, v.z);
        }
    }

    public static boolean isDrawing() {
        return drawing;
    }

    public static void useOnNothing(final Minecraft mc) {
        LocalPlayer player = mc.player;
        if (drawing || player == null || mc.level == null || player.isHandsBusy() || player.isUsingItem()) {
            return;
        }
        Wielder wielder = WIELDERS.get(player.getId());
        if (wielder == null || wielder.expires <= mc.level.getGameTime() || !Windbow.canDraw(player)) {
            return;
        }
        drawing = true;
        ClientPlayNetworking.send(new WindbowPayload(WindbowPayload.DRAW));
    }

    private static void tick(final Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            clear();
            return;
        }
        long now = level.getGameTime();
        if (drawing) {
            if (mc.gui.screen() != null || !Windbow.canDraw(player) || !WIELDERS.containsKey(player.getId())) {
                drawing = false;
                ClientPlayNetworking.send(new WindbowPayload(WindbowPayload.CANCEL));
            } else if (!mc.options.keyUse.isDown()) {
                drawing = false;
                ClientPlayNetworking.send(new WindbowPayload(WindbowPayload.RELEASE));
            }
        }
        if (mc.isPaused()) {
            return;
        }

        WIELDERS.entrySet().removeIf(entry -> entry.getValue().expires <= now || level.getEntity(entry.getKey()) == null);
        CASTS.removeIf(burst -> now - burst.start > CAST_TICKS);
        RELEASES.removeIf(release -> now - release.start > RELEASE_TICKS);

        for (Map.Entry<Integer, Wielder> entry : WIELDERS.entrySet()) {
            Wielder wielder = entry.getValue();
            if (wielder.drawStart >= 0L && level.getEntity(entry.getKey()) instanceof Player drawer) {
                drawParticles(level, drawer, now - wielder.drawStart);
            }
        }

        for (Iterator<Trail> trails = TRAILS.iterator(); trails.hasNext(); ) {
            Trail trail = trails.next();
            Entity entity = level.getEntity(trail.entityId);
            boolean moving = entity != null && entity.position().distanceToSqr(entity.xo, entity.yo, entity.zo) > 0.04D;
            if (entity != null) {
                trail.seen = true;
            }
            if (moving && now - trail.start <= TRAIL_MAX_AGE) {
                trail.points.addFirst(entity.getBoundingBox().getCenter());
                if (now % 3L == 0L) {
                    Vec3 at = trail.points.getFirst();
                    level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
                }
            } else if (!trail.points.isEmpty()) {
                trail.points.removeLast();
            }
            while (trail.points.size() > TRAIL_POINTS) {
                trail.points.removeLast();
            }
            if (trail.points.isEmpty() && (trail.seen || now - trail.start > 10L)) {
                trails.remove();
            }
        }
    }

    private static void drawParticles(final ClientLevel level, final Player player, final long held) {
        Vec3 grip = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.8D)).add(0.0D, -0.25D, 0.0D);
        if (held < 20L && held % 3L == 0L) {
            Vec3 from = grip.add(
                (level.getRandom().nextDouble() - 0.5D) * 1.6D,
                (level.getRandom().nextDouble() - 0.5D) * 1.6D,
                (level.getRandom().nextDouble() - 0.5D) * 1.6D);
            Vec3 pull = grip.subtract(from).scale(0.12D);
            level.addParticle(ParticleTypes.CLOUD, from.x, from.y, from.z, pull.x, pull.y, pull.z);
        } else if (held == 20L) {
            level.addParticle(ParticleTypes.SMALL_GUST, grip.x, grip.y, grip.z, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void collect(final LevelRenderContext ctx) {
        if (WIELDERS.isEmpty() && CASTS.isEmpty() && RELEASES.isEmpty() && TRAILS.isEmpty()) {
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
        float time = level.getGameTime() + partial;
        WindMesh mesh = new WindMesh(camera.pos);

        for (Burst burst : CASTS) {
            Entity entity = level.getEntity(burst.entityId);
            if (entity != null) {
                castSpiral(mesh, entity.getPosition(partial), time - burst.start);
            }
        }
        for (Release release : RELEASES) {
            releaseRings(mesh, release, time - release.start);
        }
        for (Map.Entry<Integer, Wielder> entry : WIELDERS.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof Player player) || player.isInvisible()) {
                continue;
            }
            boolean firstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson();
            if (entry.getValue().drawStart >= 0L) {
                windbow(mesh, player, partial, time - entry.getValue().drawStart, firstPerson);
            } else if (!firstPerson) {
                aura(mesh, player.getPosition(partial), time + entry.getKey() * 7);
            }
        }
        for (Trail trail : TRAILS) {
            trail(mesh, trail, level.getEntity(trail.entityId), partial);
        }

        if (!mesh.isEmpty()) {
            collector.order(1).submitCustomGeometry(pose, WindRenderTypes.RIBBON, mesh::emit);
        }
    }

    private static void castSpiral(final WindMesh mesh, final Vec3 feet, final float age) {
        float life = Mth.clamp(age / CAST_TICKS, 0.0F, 1.0F);
        float head = Mth.clamp(age / 16.0F, 0.0F, 1.0F) * 1.35F;
        for (int strand = 0; strand < 3; strand++) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= 18; i++) {
                double t = head - 0.6D + 0.6D * i / 18.0D;
                if (t < 0.0D || t > 1.15D) {
                    continue;
                }
                double angle = strand * Math.PI * 2.0D / 3.0D + t * 8.5D + age * 0.12D;
                double radius = 1.05D - 0.4D * t;
                points.add(feet.add(Math.cos(angle) * radius, t * 2.1D, Math.sin(angle) * radius));
            }
            mesh.ribbon(points, 0.13D, true, strand * 0.31F, Math.max(0.0F, life * 2.0F - 1.0F), false);
        }
        if (age > 8.0F) {
            float spread = Mth.clamp((age - 8.0F) / 16.0F, 0.0F, 1.0F);
            double radius = 0.5D + 2.2D * (1.0D - (1.0D - spread) * (1.0D - spread));
            for (int i = 0; i < 4; i++) {
                mesh.arc(feet.add(0.0D, 0.12D, 0.0D), UP, radius, i * Math.PI / 2.0D + age * 0.08D, 1.3D, 0.12D,
                    i * 0.23F, spread * spread);
            }
        }
    }

    private static void aura(final WindMesh mesh, final Vec3 feet, final float time) {
        float cycle = time % 36.0F;
        if (cycle > 16.0F) {
            return;
        }
        float fade = Math.max(0.0F, (cycle - 9.0F) / 7.0F);
        for (int i = 0; i < 2; i++) {
            mesh.arc(feet.add(0.0D, 0.18D + 0.22D * i + cycle * 0.012D, 0.0D), UP, 0.52D,
                time * (i == 0 ? 0.3D : -0.25D) + i * 3.0D, 1.9D, 0.055D, i * 0.5F, fade);
        }
    }

    private static void windbow(
        final WindMesh mesh, final Player player, final float partial, final float held, final boolean firstPerson
    ) {
        float pull = Mth.clamp(held / 20.0F, 0.0F, 1.0F);
        float form = Mth.clamp((held - 2.0F) / 5.0F, 0.0F, 1.0F);
        if (form <= 0.0F) {
            return;
        }
        Vec3 aim = player.getViewVector(partial);
        Vec3 across = aim.cross(UP);
        float yaw = player.getViewYRot(partial) * Mth.DEG_TO_RAD;
        if (across.lengthSqr() < 1.0E-4D) {
            across = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
        }
        across = across.normalize();
        Vec3 up = across.cross(aim).normalize();
        double hand = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;

        Vec3 grip;
        double scale;
        if (firstPerson) {
            grip = player.getEyePosition(partial).add(aim.scale(0.85D))
                .add(across.scale(hand * 0.24D)).add(up.scale(-0.14D));
            scale = 0.55D;
        } else {
            float bodyYaw = player.getPreciseBodyRotation(partial) * Mth.DEG_TO_RAD;
            Vec3 bodyRight = new Vec3(-Mth.cos(bodyYaw), 0.0D, -Mth.sin(bodyYaw));
            double height = player.isCrouching() ? 1.05D : 1.3D;
            grip = player.getPosition(partial).add(0.0D, height, 0.0D)
                .add(bodyRight.scale(hand * 0.24D)).add(aim.scale(0.64D));
            scale = 1.0D;
        }
        Vec3 limb = up.add(across.scale(hand * 0.3D)).normalize();

        double half = 0.62D * scale * form;
        double bend = (0.2D + 0.14D * pull) * scale * form;
        List<Vec3> bow = new ArrayList<>();
        for (int i = -8; i <= 8; i++) {
            double s = i / 8.0D;
            double back = bend * s * s - 0.12D * scale * Math.pow(Math.abs(s), 6.0D);
            bow.add(grip.add(limb.scale(s * half)).subtract(aim.scale(back)));
        }
        mesh.ribbon(bow, 0.06D * scale, false, 0.1F, 1.0F - form, true);

        Vec3 nock = grip.subtract(aim.scale((0.2D + 0.4D * pull) * scale));
        mesh.line(bow.get(0), nock, 0.018D * scale, 0.6F, true);
        mesh.line(nock, bow.get(bow.size() - 1), 0.018D * scale, 0.7F, true);

        Vec3 tip = nock.add(aim.scale(0.95D * scale * form));
        mesh.line(nock, tip, 0.035D * scale, 0.3F, true);
        for (double side : new double[] {-1.0D, 1.0D}) {
            mesh.line(tip.add(aim.scale(0.06D * scale)),
                tip.subtract(aim.scale(0.16D * scale)).add(limb.scale(side * 0.11D * scale)), 0.035D * scale, 0.4F, true);
            mesh.line(nock.add(aim.scale(0.18D * scale)),
                nock.add(limb.scale(side * 0.1D * scale)), 0.035D * scale, 0.8F, true);
        }

        if (pull >= 1.0F) {
            double beat = (held % 6.0F) / 6.0D;
            mesh.arc(grip.add(aim.scale(0.2D * scale)), aim, (0.14D + 0.2D * beat) * scale, 0.0D, Math.PI * 2.0D,
                0.045D * scale, 0.9F, (float) beat);
        }
    }

    private static void releaseRings(final WindMesh mesh, final Release release, final float age) {
        float life = Mth.clamp(age / RELEASE_TICKS, 0.0F, 1.0F);
        double eased = 1.0D - (1.0D - life) * (1.0D - life);
        for (int ring = 0; ring < 2; ring++) {
            Vec3 center = release.origin.add(release.aim.scale(ring * 0.7D + eased * 0.8D));
            double radius = (0.2D + eased * 0.75D) * (1.0D - ring * 0.35D);
            for (int i = 0; i < 3; i++) {
                mesh.arc(center, release.aim, radius, i * Math.PI * 2.0D / 3.0D + age * 0.25D, 1.6D,
                    0.09D * (1.0D - 0.5D * life), ring * 0.4F + i * 0.17F, life * life);
            }
        }
    }

    private static void trail(
        final WindMesh mesh, final Trail trail, final Entity entity, final float partial
    ) {
        if (trail.points.isEmpty()) {
            return;
        }
        List<Vec3> spine = new ArrayList<>();
        boolean moving = entity != null && entity.position().distanceToSqr(entity.xo, entity.yo, entity.zo) > 0.04D;
        if (moving) {
            spine.add(entity.getPosition(partial).add(0.0D, entity.getBbHeight() * 0.5D, 0.0D));
        }
        Iterator<Vec3> points = trail.points.iterator();
        if (moving) {
            points.next();
        }
        points.forEachRemaining(spine::add);
        if (spine.size() < 2) {
            return;
        }
        float dissolve = moving ? 0.0F : 0.5F;
        mesh.ribbon(spine, 0.09D, true, 0.15F, dissolve, false);
    }
}
