package com.aura.lamplight.folio.client.warlock;

import com.aura.lamplight.folio.warlock.WarlockPayloads;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class WarlockClient {
    private WarlockClient() {}

    public record Shot(Vec3 idol, float yaw, long startedAt) {}

    private static @Nullable Shot shot;
    private static @Nullable CommunionSession session;
    private static CameraType previousCamera = CameraType.FIRST_PERSON;
    private static boolean hidHud;

    public static @Nullable Shot shot() {
        return shot;
    }

    public static @Nullable CommunionSession session() {
        return session;
    }

    public static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(WarlockPayloads.Open.TYPE, (payload, context) ->
            context.client().execute(() -> open(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(WarlockPayloads.Closed.TYPE, (payload, context) ->
            context.client().execute(() -> close(context.client())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> restore(client));
        ClientTickEvents.END_CLIENT_TICK.register(WarlockClient::tick);
    }

    public static void leave() {
        if (session == null) {
            return;
        }
        ClientPlayNetworking.send(new WarlockPayloads.Leave());
        restore(Minecraft.getInstance());
    }

    private static void open(final Minecraft client, final WarlockPayloads.Open payload) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            return;
        }
        if (client.gui.screen() instanceof AbstractContainerScreen<?>) {
            player.closeContainer();
        }
        restore(client);
        client.gui.setScreen(null);
        previousCamera = client.options.getCameraType();
        client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (!client.gui.hud.isHidden()) {
            client.gui.hud.toggle();
            hidHud = true;
        }
        player.setYRot(payload.yaw());
        player.setXRot(0.0F);
        player.yHeadRot = payload.yaw();
        player.yBodyRot = payload.yaw();
        shot = new Shot(new Vec3(payload.x(), payload.y(), payload.z()), payload.yaw(), client.level.getGameTime());
        session = new CommunionSession(payload, player);
    }

    private static void tick(final Minecraft client) {
        if (session == null) {
            return;
        }
        Screen screen = client.gui.screen();
        if (screen != null && !(screen instanceof CommunionSession.View)) {
            leave();
            return;
        }
        session.tick();
    }

    private static void close(final Minecraft client) {
        boolean viewing = client.gui.screen() instanceof CommunionSession.View;
        restore(client);
        if (viewing) {
            client.gui.setScreen(null);
        }
    }

    private static void restore(final Minecraft client) {
        session = null;
        if (shot == null) {
            return;
        }
        shot = null;
        client.options.setCameraType(previousCamera);
        if (hidHud && client.gui.hud.isHidden()) {
            client.gui.hud.toggle();
        }
        hidHud = false;
    }
}
