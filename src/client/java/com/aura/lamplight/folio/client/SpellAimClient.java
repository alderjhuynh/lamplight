package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.AimUpdatePayload;
import com.aura.lamplight.folio.spell.AimRay;
import com.aura.lamplight.folio.spell.SpellAim;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.IObjectPicker;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import com.aura.lamplight.picturesque.tpcam.api.config.IObjectPickerConfig;
import com.aura.lamplight.picturesque.tpcam.api.util.Couple;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpellAimClient {
    private SpellAimClient() {}

    private static boolean serverHasAim;

    public static void init() {
        SpellAim.installClientResolver(caster -> caster == Minecraft.getInstance().player ? current() : null);
    }

    private static @Nullable AimRay current() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ITpcam tpcam = ITpcam.getInstance();
        if (player == null || !tpcam.isTpcam() || client.getCameraEntity() != player) {
            return null;
        }
        Camera camera = client.gameRenderer.mainCamera();
        if (!camera.isInitialized()) {
            return null;
        }

        IObjectPickerConfig config = tpcam.getClientConfig().getObjectPickerConfig();
        double range = IObjectPicker.maxInteractionRange(player);
        if (config.isCustomRaytraceDistanceEnabled()) {
            range = Math.max(range, config.getCustomRaytraceDistance());
        }
        Couple<Vec3> trace = new PickContext.Builder(camera).withEntity(player).build().entityTrace(range, 1.0F);
        Vec3 origin = trace.left();
        Vec3 direction = trace.right().subtract(origin).normalize();
        double behind = player.getEyePosition(1.0F).subtract(origin).dot(direction);
        if (behind > 0.0D) {
            origin = origin.add(direction.scale(behind));
        }
        return new AimRay(origin, direction);
    }

    public static Optional<AimRay> payload() {
        return Optional.ofNullable(current());
    }

    public static void tick(final Minecraft client) {
        if (client.player == null || !ClientPlayNetworking.canSend(AimUpdatePayload.TYPE)) {
            serverHasAim = false;
            return;
        }
        Optional<AimRay> aim = payload();
        if (aim.isPresent() || serverHasAim) {
            ClientPlayNetworking.send(new AimUpdatePayload(aim));
            serverHasAim = aim.isPresent();
        }
    }
}
