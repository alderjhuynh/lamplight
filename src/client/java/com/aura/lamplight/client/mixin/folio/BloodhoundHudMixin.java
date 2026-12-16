package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.BloodhoundClient;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.waypoints.ClientWaypointManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Hud.class)
public abstract class BloodhoundHudMixin {
    @Redirect(method = "nextContextualInfoState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/waypoints/ClientWaypointManager;hasWaypoints()Z"))
    private boolean lamplight$huntHasWaypoint(final ClientWaypointManager manager) {
        return BloodhoundClient.active() || manager.hasWaypoints();
    }
}
