package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.BloodhoundClient;
import java.util.function.Consumer;
import net.minecraft.client.gui.contextualbar.LocatorBar;
import net.minecraft.client.waypoints.ClientWaypointManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.waypoints.TrackedWaypoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocatorBar.class)
public abstract class BloodhoundLocatorBarMixin {
    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/waypoints/ClientWaypointManager;forEachWaypoint(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Consumer;)V"))
    private void lamplight$onlyQuarry(final ClientWaypointManager manager, final Entity from, final Consumer<TrackedWaypoint> draw) {
        if (!BloodhoundClient.active()) {
            manager.forEachWaypoint(from, draw);
            return;
        }
        TrackedWaypoint quarry = BloodhoundClient.waypoint();
        if (quarry != null) {
            draw.accept(quarry);
        }
    }
}
