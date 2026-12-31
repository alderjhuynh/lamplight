package com.aura.lamplight.folio.client;

import com.aura.lamplight.client.mixin.picturesque.raytrace.GameRendererAccessor;
import com.aura.lamplight.folio.BloodhoundPayload;
import com.aura.lamplight.folio.Folio;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import org.jspecify.annotations.Nullable;

public final class BloodhoundClient {
    private BloodhoundClient() {}

    private static final Identifier CHAIN_ID = Folio.id("bloodhound");
    private static final int WAYPOINT_RED = 0xFFFF0000;

    private static boolean active;
    private static @Nullable UUID quarry;
    private static @Nullable TrackedWaypoint waypoint;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(BloodhoundPayload.TYPE, (payload, context) ->
            context.client().execute(() -> apply(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
    }

    private static void apply(final BloodhoundPayload payload) {
        if (!payload.active()) {
            clear();
            return;
        }
        active = true;
        quarry = payload.located() ? payload.quarry() : null;
        if (payload.located()) {
            Waypoint.Icon icon = new Waypoint.Icon();
            icon.color = Optional.of(WAYPOINT_RED);
            waypoint = TrackedWaypoint.setPosition(payload.quarry(), icon, payload.pos());
        } else {
            waypoint = null;
        }
    }

    private static void clear() {
        active = false;
        quarry = null;
        waypoint = null;
    }

    public static boolean active() {
        return active;
    }

    public static boolean isQuarry(final Entity entity) {
        return quarry != null && quarry.equals(entity.getUUID());
    }

    public static @Nullable TrackedWaypoint waypoint() {
        return waypoint;
    }

    public static void renderGrade(final Minecraft client) {
        if ((!active && CrimsonStepClient.darkness() <= 0.0F) || client.level == null) {
            return;
        }
        PostChain chain = client.getShaderManager().getPostChain(CHAIN_ID, LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) {
            GameRendererAccessor access = (GameRendererAccessor) client.gameRenderer;
            chain.process(access.picturesque$getMainRenderTarget(), access.picturesque$getResourcePool());
        }
    }
}
