package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.CrimsonStepPayload;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class CrimsonStepClient {
    private CrimsonStepClient() {}

    private static final int MAX_TICKS = 12;
    private static final int LINGER_TICKS = 5;
    private static final float FADE_IN = 1.5F;
    private static final float FADE_OUT = 3.0F;
    private static final float GHOST_LIFE = 16.0F;
    private static final float GHOST_FADE = 6.0F;
    private static final float TURN_NANOS = 150_000_000.0F;

    private static final class Ghost {
        final int entityId;
        final long born;
        Vec3 from;
        final float life;
        final boolean destination;
        boolean arrived;

        Ghost(final int entityId, final long born, final Vec3 from, final float life, final boolean arrived,
              final boolean destination) {
            this.entityId = entityId;
            this.born = born;
            this.from = from;
            this.life = life;
            this.arrived = arrived;
            this.destination = destination;
        }
    }

    public record GhostView(Vec3 from, float alpha, boolean overlay) {}
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static final Map<Integer, Long> STEPPING = new HashMap<>();
    private static long ticks;
    private static long darkStart;
    private static long darkEnd;

    private static int faceTarget = -1;
    private static long turnStart;
    private static float startYaw;
    private static float startPitch;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(CrimsonStepPayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ticks++;
            STEPPING.values().removeIf(end -> end <= ticks);
            GHOSTS.removeIf(g -> ticks - g.born > g.life);
        });
    }

    private static void clear() {
        GHOSTS.clear();
        STEPPING.clear();
        darkStart = darkEnd = 0L;
        faceTarget = -1;
    }

    private static void apply(final CrimsonStepPayload p) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        boolean self = player.getId() == p.entityId();
        if (!p.arrived()) {
            GHOSTS.add(new Ghost(p.entityId(), ticks, p.from(), GHOST_LIFE, false, false));
            GHOSTS.add(new Ghost(p.entityId(), ticks, p.to(), GHOST_LIFE, false, true));
            STEPPING.put(p.entityId(), ticks + MAX_TICKS);
            if (self) {
                darkStart = ticks;
                darkEnd = ticks + MAX_TICKS;
                faceTarget = -1;
            }
            return;
        }
        for (Ghost ghost : GHOSTS) {
            if (ghost.entityId == p.entityId() && !ghost.arrived) {
                ghost.arrived = true;
                if (ghost.destination) {
                    ghost.from = p.to();
                }
            }
        }
        STEPPING.put(p.entityId(), ticks + LINGER_TICKS);
        if (self) {
            darkEnd = ticks + LINGER_TICKS;
            if (p.faceTarget() >= 0) {
                beginTurn(player, p.faceTarget());
            }
        }
    }

    public static void markStepping(final int entityId) {
        STEPPING.put(entityId, ticks + LINGER_TICKS);
    }

    public static void face(final int targetId) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            beginTurn(player, targetId);
        }
    }

    public static boolean isStepping(final Entity entity) {
        return !STEPPING.isEmpty() && STEPPING.containsKey(entity.getId());
    }

    public static void addGhost(final int entityId, final Vec3 at, final float life) {
        if (life > 0.0F) {
            GHOSTS.add(new Ghost(entityId, ticks, at, life, true, false));
        }
    }

    public static List<GhostView> ghostViews(final int entityId) {
        List<GhostView> views = null;
        float now = 0.0F;
        for (Ghost ghost : GHOSTS) {
            if (ghost.entityId != entityId || !ghost.arrived) {
                continue;
            }
            if (views == null) {
                views = new ArrayList<>();
                now = ticks + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            }
            float age = now - ghost.born;
            if (age < 0.0F || age > ghost.life) {
                continue;
            }
            views.add(new GhostView(ghost.from, Mth.clamp((ghost.life - age) / GHOST_FADE, 0.0F, 1.0F), ghost.destination));
        }
        return views == null ? List.of() : views;
    }

    public static float darkness() {
        if (darkEnd == 0L) {
            return 0.0F;
        }
        float now = ticks + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float in = Mth.clamp((now - darkStart) / FADE_IN, 0.0F, 1.0F);
        float out = Mth.clamp((darkEnd + FADE_OUT - now) / FADE_OUT, 0.0F, 1.0F);
        return Math.min(in, out);
    }


    private static void beginTurn(final LocalPlayer player, final int targetId) {
        ITpcam tpcam = ITpcam.getInstance();
        boolean third = tpcam.isTpcam();
        startYaw = third ? tpcam.getCamera().getYRot() : player.getYRot();
        startPitch = third ? tpcam.getCamera().getXRot() : player.getXRot();
        turnStart = System.nanoTime();
        faceTarget = targetId;
    }

    public static void turnCamera() {
        if (faceTarget < 0) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        Entity target = client.level == null ? null : client.level.getEntity(faceTarget);
        if (player == null || target == null) {
            faceTarget = -1;
            return;
        }
        float progress = Math.min(1.0F, (System.nanoTime() - turnStart) / TURN_NANOS);
        float eased = progress * progress * (3.0F - 2.0F * progress);

        Vec3 eye = player.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter();
        float[] body = look(eye, aim);
        float[] view = body;

        ITpcam tpcam = ITpcam.getInstance();
        if (tpcam.isTpcam()) {
            Vec3 offset = tpcam.getCamera().getRenderOffset();
            for (int i = 0; i < 5; i++) {
                Vec3 forward = Vec3.directionFromRotation(view[1], view[0]);
                Vec3 up = Vec3.directionFromRotation(view[1] - 90.0F, view[0]);
                Vec3 left = up.cross(forward);
                Vec3 camera = eye.add(up.scale(offset.y)).add(left.scale(offset.x)).add(forward.scale(-offset.z));
                view = look(camera, aim);
            }
            tpcam.getCamera().setYRot(Mth.rotLerp(eased, startYaw, view[0]));
            tpcam.getCamera().setXRot(Mth.lerp(eased, startPitch, view[1]));
        }
        player.setYRot(Mth.rotLerp(eased, startYaw, body[0]));
        player.setXRot(Mth.lerp(eased, startPitch, body[1]));
        player.yRotO = player.getYRot();
        player.xRotO = player.getXRot();

        if (progress >= 1.0F) {
            faceTarget = -1;
        }
    }

    private static float[] look(final Vec3 from, final Vec3 to) {
        Vec3 d = to.subtract(from);
        float yaw = Mth.wrapDegrees((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F);
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        return new float[] {yaw, pitch};
    }
}
