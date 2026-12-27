package com.aura.lamplight.folio.client.wind;

import com.aura.lamplight.folio.GalefistPayload;
import com.aura.lamplight.puppeteer.fpanims.CastPoses;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GalefistClient {
    private GalefistClient() {}

    private static final int FULL_CHARGE_TICKS = 20;
    private static final int PUNCH_TICKS = 14;
    private static final int EXTEND_TICK = 3;
    private static final int IMPACT_TICKS = 12;
    private static final int TRAIL_TICKS = 16;

    private static final Vec3 FP_ELBOW = new Vec3(0.617D, -0.641D, -0.812D);
    private static final Vec3 FP_FIST = new Vec3(0.755D, -0.440D, -1.095D);

    private static final class Cast {
        long start;
        float power;
        boolean punching;
        Vec3 burstDir;
    }

    private record Impact(long start, int stage, float power, Vec3 pos, Vec3 axis) {}

    private static final class Trail {
        long start;
        final Deque<Vec3> points = new ArrayDeque<>();
    }

    private record Anchor(long time, Vec3 elbow, Vec3 fist) {}

    private record Arm(Vec3 elbow, Vec3 fist) {}

    private static final Map<Integer, Cast> CASTS = new HashMap<>();
    private static final Map<Integer, Anchor> ANCHORS = new HashMap<>();
    private static final Map<Integer, Trail> TRAILS = new HashMap<>();
    private static final List<Impact> IMPACTS = new ArrayList<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(GalefistPayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(context.client(), payload)));
        ClientTickEvents.END_CLIENT_TICK.register(GalefistClient::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(GalefistClient::collect);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new GalefistLayer(avatar));
            }
        });
    }

    private static void clear() {
        CASTS.clear();
        ANCHORS.clear();
        TRAILS.clear();
        IMPACTS.clear();
    }

    public static boolean isAnimating(final int entityId) {
        return CASTS.containsKey(entityId);
    }

    static void anchor(final int entityId, final Vec3 elbow, final Vec3 fist) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            ANCHORS.put(entityId, new Anchor(level.getGameTime(), elbow, fist));
        }
    }

    private static void apply(final Minecraft mc, final GalefistPayload payload) {
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        int id = payload.entityId();
        switch (payload.stage()) {
            case GalefistPayload.CHARGE -> {
                Cast cast = new Cast();
                cast.start = now;
                CASTS.put(id, cast);
            }
            case GalefistPayload.PUNCH -> {
                Cast cast = new Cast();
                cast.start = now;
                cast.power = payload.power();
                cast.punching = true;
                CASTS.put(id, cast);
                if (level.getEntity(id) instanceof Player player) {
                    if (firstPerson(mc, player)) {
                        punchBurst(mc, player, payload.dir(), payload.power());
                    } else {
                        cast.burstDir = payload.dir();
                    }
                }
            }
            case GalefistPayload.CANCEL -> CASTS.remove(id);
            default -> {
                IMPACTS.add(new Impact(now, payload.stage(), payload.power(), payload.pos(), payload.dir().normalize()));
                impactBurst(mc, payload);
                Entity caster = level.getEntity(id);
                if (payload.stage() == GalefistPayload.HIT_BLOCK && caster != null && !caster.isPassenger()) {
                    Trail trail = new Trail();
                    trail.start = now;
                    TRAILS.put(id, trail);
                }
            }
        }
    }

    private static boolean firstPerson(final Minecraft mc, final Entity entity) {
        return entity == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static Arm arm(final Player player, final float partial) {
        Anchor anchor = ANCHORS.get(player.getId());
        if (anchor != null && player.level().getGameTime() - anchor.time() <= 2L
            && !firstPerson(Minecraft.getInstance(), player)) {
            Vec3 at = player.getPosition(partial);
            return new Arm(at.add(anchor.elbow()), at.add(anchor.fist()));
        }
        Vec3 forward = player.getViewVector(partial);
        float yaw = player.getViewYRot(partial) * Mth.DEG_TO_RAD;
        double side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
        Vec3 fist = player.getEyePosition(partial).add(forward.scale(0.7D)).add(right.scale(0.36D * side)).add(0.0D, -0.35D, 0.0D);
        return new Arm(fist.subtract(forward.scale(0.35D)).add(0.0D, -0.08D, 0.0D), fist);
    }

    private static void particle(
        final Minecraft mc, final ParticleOptions options, final Vec3 at, final Vec3 velocity,
        final int lifetime, final float scale
    ) {
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        Particle particle = mc.particleEngine.createParticle(options, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
        if (particle == null) {
            return;
        }
        particle.setParticleSpeed(velocity.x, velocity.y, velocity.z);
        if (lifetime > 0) {
            particle.setLifetime(lifetime);
        }
        if (scale != 1.0F) {
            particle.scale(scale);
        }
    }

    private static Vec3 randomUnit(final RandomSource random) {
        Vec3 v = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        return v.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : v.normalize();
    }

    private static void gatherParticles(final Minecraft mc, final Player player, final long age) {
        RandomSource random = mc.level.getRandom();
        boolean own = firstPerson(mc, player);
        Vec3 fist = arm(player, 1.0F).fist();
        for (int i = 0; i < (own ? 1 : 2); i++) {
            Vec3 out = randomUnit(random);
            if (own) {
                out = out.add(player.getViewVector(1.0F).scale(1.2D)).normalize();
            }
            Vec3 from = fist.add(out.scale(1.5D + random.nextDouble() * 0.8D));
            Vec3 velocity = fist.subtract(from).scale(1.0D / 5.7D).add(0.0D, -0.018D, 0.0D);
            particle(mc, ParticleTypes.POOF, from, velocity, 8, own ? 0.35F : 0.55F);
        }
        if (age == FULL_CHARGE_TICKS && !own) {
            particle(mc, ParticleTypes.SMALL_GUST, fist, Vec3.ZERO, 0, 2.0F);
        }
    }

    private static void punchBurst(final Minecraft mc, final Player player, final Vec3 dir, final float power) {
        RandomSource random = mc.level.getRandom();
        Arm arm = arm(player, 1.0F);
        boolean own = firstPerson(mc, player);
        if (!own) {
            particle(mc, ParticleTypes.SMALL_GUST, arm.elbow(), Vec3.ZERO, 0, 2.0F);
            particle(mc, ParticleTypes.SMALL_GUST, arm.fist(), Vec3.ZERO, 0, 2.5F);
        }
        particle(mc, ParticleTypes.SMALL_GUST, arm.fist().add(dir.scale(1.0D)), Vec3.ZERO, 0, 3.0F);
        int count = 6 + (int) (10 * power);
        for (int i = 0; i < count; i++) {
            Vec3 along = arm.elbow().lerp(arm.fist(), random.nextDouble()).add(dir.scale(own ? 0.5D : 0.2D));
            Vec3 velocity = dir.scale(0.12D + random.nextDouble() * 0.2D).add(randomUnit(random).scale(0.04D));
            particle(mc, ParticleTypes.POOF, along, velocity, 7, own ? 0.3F : 0.5F);
        }
    }

    private static void impactBurst(final Minecraft mc, final GalefistPayload payload) {
        if (payload.stage() == GalefistPayload.WHIFF) {
            particle(mc, ParticleTypes.SMALL_GUST, payload.pos(), Vec3.ZERO, 0, 4.0F);
            return;
        }
        RandomSource random = mc.level.getRandom();
        Vec3 axis = payload.dir().normalize();
        boolean block = payload.stage() == GalefistPayload.HIT_BLOCK;
        Vec3 at = payload.pos().add(axis.scale(block ? 0.2D : -0.2D));
        float power = payload.power();
        Vec3[] plane = basis(axis);

        particle(mc, ParticleTypes.GUST, at, Vec3.ZERO, 0, 0.6F + 0.6F * power);
        if (power > 0.8F) {
            particle(mc, ParticleTypes.GUST_EMITTER_SMALL, at, Vec3.ZERO, 0, 1.0F);
        }
        for (int i = 0; i < 4; i++) {
            particle(mc, ParticleTypes.SMALL_GUST, at.add(randomUnit(random).scale(0.6D)), Vec3.ZERO, 0, 2.0F);
        }
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI * 2.0D / 20.0D;
            Vec3 out = plane[0].scale(Math.cos(a)).add(plane[1].scale(Math.sin(a)));
            particle(mc, ParticleTypes.POOF, at.add(out.scale(0.2D)), out.scale(0.12D + 0.16D * power), 10, 0.7F);
        }
        if (block) {
            BlockState state = Block.stateById(payload.blockState());
            if (!state.isAir()) {
                BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, state);
                for (int i = 0; i < 12 + (int) (20 * power); i++) {
                    Vec3 spread = randomUnit(random);
                    particle(mc, chips, at.add(spread.scale(0.3D)), spread.add(axis).scale(0.2D), 0, 1.0F);
                }
                for (int i = 0; i < 8; i++) {
                    particle(mc, ParticleTypes.DUST_PLUME, at.add(randomUnit(random).scale(0.4D)), axis.scale(0.08D), 0, 1.5F);
                }
            }
        } else {
            particle(mc, ParticleTypes.SWEEP_ATTACK, at, Vec3.ZERO, 0, 1.0F);
        }
    }

    private static void tick(final Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) {
            clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        long now = level.getGameTime();
        CASTS.entrySet().removeIf(entry -> !(level.getEntity(entry.getKey()) instanceof Player player)
            || !player.isAlive()
            || entry.getValue().punching && now - entry.getValue().start >= PUNCH_TICKS);
        IMPACTS.removeIf(impact -> now - impact.start() >= IMPACT_TICKS);
        TRAILS.entrySet().removeIf(entry -> now - entry.getValue().start >= TRAIL_TICKS
            || level.getEntity(entry.getKey()) == null);

        for (Map.Entry<Integer, Cast> entry : CASTS.entrySet()) {
            if (!entry.getValue().punching && level.getEntity(entry.getKey()) instanceof Player player) {
                gatherParticles(mc, player, now - entry.getValue().start);
            }
        }
        for (Map.Entry<Integer, Cast> entry : CASTS.entrySet()) {
            Cast cast = entry.getValue();
            if (cast.burstDir != null && now - cast.start >= EXTEND_TICK
                && level.getEntity(entry.getKey()) instanceof Player player) {
                punchBurst(mc, player, cast.burstDir, cast.power);
                cast.burstDir = null;
            }
        }
        for (Map.Entry<Integer, Trail> entry : TRAILS.entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            Deque<Vec3> points = entry.getValue().points;
            points.addFirst(entity.position());
            while (points.size() > 7) {
                points.removeLast();
            }
            particle(mc, ParticleTypes.POOF, entity.position().add(0.0D, 0.2D, 0.0D), Vec3.ZERO, 8, 0.6F);
        }
    }

    private static void collect(final LevelRenderContext ctx) {
        if (CASTS.isEmpty() && IMPACTS.isEmpty() && TRAILS.isEmpty()) {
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
        WindMesh mesh = new WindMesh(camera.pos, camera.pos, 2.0F);

        for (Map.Entry<Integer, Cast> entry : CASTS.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof Player player) || firstPerson(mc, player)
                || player.isInvisible()) {
                continue;
            }
            Cast cast = entry.getValue();
            Arm arm = arm(player, partial);
            float age = Math.max(0.0F, now - cast.start + partial);
            if (cast.punching) {
                age -= EXTEND_TICK - 1;
                if (age < 0.0F) {
                    continue;
                }
            }
            handWind(mesh, cast, arm.elbow(), arm.fist(), player.getViewVector(partial), age, 1.0D, 1.7D);
        }
        for (Impact impact : IMPACTS) {
            impactWind(mesh, impact, Math.max(0.0F, now - impact.start() + partial));
        }
        for (Map.Entry<Integer, Trail> entry : TRAILS.entrySet()) {
            trailWind(mesh, entry.getValue(), Math.max(0.0F, now - entry.getValue().start + partial));
        }

        if (!mesh.isEmpty()) {
            collector.order(1).submitCustomGeometry(pose, WindRenderTypes.RIBBON, mesh::emit);
        }
    }

    private static Vec3[] basis(final Vec3 axis) {
        Vec3 forward = axis.normalize();
        Vec3 a = Math.abs(forward.y) > 0.99D
            ? new Vec3(1.0D, 0.0D, 0.0D)
            : forward.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        return new Vec3[] {a, forward.cross(a)};
    }

    private static float smooth(final float x) {
        float t = Mth.clamp(x, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void handWind(
        final WindMesh mesh, final Cast cast, final Vec3 elbow, final Vec3 fist, final Vec3 aim,
        final float age, final double scale, final double reach
    ) {
        if (!cast.punching) {
            float charge = Math.min(1.0F, age / FULL_CHARGE_TICKS);
            inflow(mesh, fist, age, reach, scale);
            ball(mesh, fist, fist.subtract(elbow), age, charge, scale);
            return;
        }
        float out = smooth(age / 2.0F);
        float dissolve = Mth.clamp((age - 4.0F) / 7.0F, 0.0F, 1.0F);
        double force = 0.6D + 0.4D * cast.power;
        Vec3 dir = aim.normalize();
        Vec3[] side = basis(dir);
        
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 0.5D + 0.6D;
            Vec3 off = side[0].scale(Math.cos(a)).add(side[1].scale(Math.sin(a))).scale(0.18D * scale);
            Vec3 from = elbow.subtract(dir.scale(0.25D * scale)).add(off);
            Vec3 to = fist.add(dir.scale(1.0D * out * force * scale)).add(off.scale(0.35D));
            List<Vec3> points = new ArrayList<>(7);
            for (int j = 0; j <= 6; j++) {
                points.add(from.lerp(to, j / 6.0D).add(off.scale(Math.sin(Math.PI * j / 6.0D) * 0.4D)));
            }
            mesh.ribbon(points, 0.032D * scale, true, 0.17F * (i + 1), dissolve, false);
        }
        for (int k = 0; k < 3; k++) {
            float local = age - k * 0.7F;
            if (local < 0.0F) {
                continue;
            }
            Vec3 center = fist.add(dir.scale((0.25D + 0.38D * k + 0.05D * local) * scale * force));
            mesh.arc(center, dir, (0.16D + 0.08D * k + 0.035D * local) * scale * force, age * 0.5D + k, Math.PI * 2.0D,
                0.035D * scale, 0.29F * (k + 1), Mth.clamp((local - 3.0F) / 6.0F, 0.0F, 1.0F));
        }
    }
    
    private static void inflow(final WindMesh mesh, final Vec3 fist, final float age, final double reach, final double scale) {
        for (int i = 0; i < 6; i++) {
            float phase = (age / 11.0F + i / 6.0F) % 1.0F;
            if (age / 11.0F < phase) {
                continue;
            }
            Vec3 axis = new Vec3(Math.cos(i * 2.4D), Math.sin(i * 1.7D) * 0.8D, Math.sin(i * 2.4D)).normalize();
            Vec3[] plane = basis(axis);
            List<Vec3> points = new ArrayList<>(13);
            for (int j = 0; j <= 12; j++) {
                double q = Math.max(0.0D, phase - 0.3D * (1.0D - j / 12.0D));
                double r = reach * Math.pow(1.0D - q, 1.3D);
                double a = i * 1.3D + q * 6.0D;
                points.add(fist.add(plane[0].scale(Math.cos(a) * r))
                    .add(plane[1].scale(Math.sin(a) * r))
                    .add(axis.scale(r * 0.3D)));
            }
            mesh.ribbon(points, 0.045D * scale, true, 0.13F * (i + 1), Mth.clamp((0.2F - phase) * 3.0F, 0.0F, 1.0F), false);
        }
    }

    private static void ball(
        final WindMesh mesh, final Vec3 fist, final Vec3 along, final float age, final float charge, final double scale
    ) {
        if (charge < 0.1F) {
            return;
        }
        Vec3 forward = along.normalize();
        Vec3[] side = basis(forward);
        Vec3[] axes = {forward, side[0].add(forward.scale(0.4D)), side[1].add(forward.scale(0.4D))};
        for (int i = 0; i < axes.length; i++) {
            double radius = (0.23D - 0.035D * i) * (0.6D + 0.4D * charge) * scale;
            mesh.arc(fist, axes[i], radius, age * (0.7D + 0.2D * i) * (i == 1 ? -1.0D : 1.0D), 2.5D + 2.0D * charge,
                (0.018D + 0.018D * charge) * scale, 0.31F * (i + 1), 0.0F);
        }
    }

    private static void impactWind(final WindMesh mesh, final Impact impact, final float age) {
        boolean whiff = impact.stage() == GalefistPayload.WHIFF;
        boolean block = impact.stage() == GalefistPayload.HIT_BLOCK;
        Vec3 axis = impact.axis();
        Vec3 at = impact.pos().add(axis.scale(block ? 0.08D : 0.0D));
        double size = (whiff ? 0.5D : 1.0D) * (1.0D + impact.power());

        for (int k = 0; k < (whiff ? 2 : 3); k++) {
            float local = age - k * 1.2F;
            if (local < 0.0F) {
                continue;
            }
            float grow = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, local / 8.0F), 3.0D);
            mesh.arc(at.add(axis.scale(k * 0.12D * (block ? 1.0D : -1.0D))), axis,
                0.2D + grow * size * (1.1D - 0.25D * k), k * 1.9D, Math.PI * 2.0D,
                0.09D - 0.02D * k, 0.23F * (k + 1), Mth.clamp((local - 3.0F) / 6.0F, 0.0F, 1.0F));
        }
        if (whiff) {
            return;
        }
        Vec3[] plane = basis(axis);
        float head = smooth(age / 4.0F);
        float tail = smooth((age - 2.0F) / 6.0F);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2.0D / 9.0D + 0.35D;
            Vec3 out = plane[0].scale(Math.cos(a)).add(plane[1].scale(Math.sin(a)));
            double length = size * (i % 2 == 0 ? 1.5D : 1.0D);
            Vec3 from = at.add(out.scale(0.15D + length * tail));
            Vec3 to = at.add(out.scale(0.3D + length * head));
            to = to.add(axis.scale(0.35D * head));
            mesh.ribbon(List.of(from, from.lerp(to, 0.5D), to), 0.07D, true, 0.11F * (i + 1),
                Mth.clamp((age - 6.0F) / 5.0F, 0.0F, 1.0F), false);
        }
    }

    private static void trailWind(final WindMesh mesh, final Trail trail, final float age) {
        if (trail.points.size() < 3) {
            return;
        }
        List<Vec3> history = new ArrayList<>(trail.points);
        history.removeFirst();
        if (history.size() < 2) {
            return;
        }
        Vec3[] plane = basis(history.getFirst().subtract(history.getLast()).add(0.0D, 1.0E-4D, 0.0D));
        float dissolve = Mth.clamp((age - 8.0F) / 8.0F, 0.0F, 1.0F);
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI * 2.0D / 3.0D;
            Vec3 off = plane[0].scale(Math.cos(a) * 0.45D).add(plane[1].scale(Math.sin(a) * 0.45D)).add(0.0D, 0.6D, 0.0D);
            List<Vec3> points = new ArrayList<>(history.size());
            for (Vec3 p : history) {
                points.add(p.add(off));
            }
            mesh.ribbon(points, 0.08D, true, 0.27F * (i + 1), dissolve, false);
        }
    }

    public static void poseFirstPersonArm(final PoseStack pose, final Player player, final HumanoidArm arm, final float partial) {
        Cast cast = CASTS.get(player.getId());
        if (cast == null) {
            return;
        }
        float age = Math.max(0.0F, player.level().getGameTime() - cast.start + partial);
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        boolean main = arm == player.getMainArm();
        Vector3f restShoulder = new Vector3f(
            (float) CastPoses.REST_SHOULDER[0] * side, (float) CastPoses.REST_SHOULDER[1], (float) CastPoses.REST_SHOULDER[2]);
        Vector3f restDir = new Vector3f(
            (float) CastPoses.REST_DIR[0] * side, (float) CastPoses.REST_DIR[1], (float) CastPoses.REST_DIR[2]).normalize();

        Vector3f heldShoulder = main
            ? new Vector3f(0.55F * side, -0.60F, -0.36F)
            : new Vector3f(0.58F * side, -0.74F, -0.56F);
        Vector3f heldDir = (main
            ? new Vector3f(-0.22F * side, 0.36F, -0.90F)
            : new Vector3f(-0.26F * side, 0.36F, -0.90F)).normalize();

        Vector3f shoulder;
        Vector3f dir;
        if (!cast.punching) {
            float in = smooth(age / 6.0F);
            shoulder = new Vector3f(restShoulder).lerp(heldShoulder, in);
            dir = new Vector3f(restDir).lerp(heldDir, in).normalize();
            if (main && age > FULL_CHARGE_TICKS) {
                shoulder.add(Mth.sin(age * 3.7F) * 0.006F, Mth.sin(age * 4.9F) * 0.006F, 0.0F);
            }
        } else {
            Vector3f hitShoulder = main
                ? new Vector3f(0.34F * side, -0.34F, -0.70F)
                : new Vector3f(0.74F * side, -1.05F, -0.40F);
            Vector3f hitDir = (main ? new Vector3f(-0.36F * side, 0.22F, -0.91F) : restDir).normalize(new Vector3f());
            float out = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, age / 2.0F), 3.0D);
            float back = smooth((age - 6.0F) / (PUNCH_TICKS - 6.0F));
            shoulder = new Vector3f(heldShoulder).lerp(hitShoulder, out).lerp(restShoulder, back);
            dir = new Vector3f(heldDir).lerp(hitDir, out).lerp(restDir, back).normalize();
        }

        pose.translate(shoulder.x, shoulder.y, shoulder.z);
        pose.mulPose(new Quaternionf().rotationTo(restDir, dir));
        pose.translate(-restShoulder.x, -restShoulder.y, -restShoulder.z);
    }

    public static void submitFirstPersonWind(
        final PoseStack pose, final SubmitNodeCollector collector, final Player player, final float partial
    ) {
        Cast cast = CASTS.get(player.getId());
        if (cast == null) {
            return;
        }
        double side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        Vec3 elbow = new Vec3(FP_ELBOW.x * side, FP_ELBOW.y, FP_ELBOW.z);
        Vec3 fist = new Vec3(FP_FIST.x * side, FP_FIST.y, FP_FIST.z);

        Matrix4f inverse = new Matrix4f(pose.last().pose()).invert();
        Vector3f eye = inverse.transformPosition(new Vector3f());
        Vector3f ahead = inverse.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));

        WindMesh mesh = new WindMesh(new Vec3(eye.x, eye.y, eye.z), Vec3.ZERO, 3.0F);
        float age = Math.max(0.0F, player.level().getGameTime() - cast.start + partial);
        handWind(mesh, cast, elbow, fist, new Vec3(ahead.x, ahead.y, ahead.z), age, 0.7D, 0.6D);
        if (!mesh.isEmpty()) {
            collector.order(1).submitCustomGeometry(pose, WindRenderTypes.RIBBON, mesh::emit);
        }
    }
}
