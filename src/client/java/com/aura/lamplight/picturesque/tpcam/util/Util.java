package com.aura.lamplight.picturesque.tpcam.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public class Util {
   public static boolean isImprovedTransparencyEnabled() {
      Minecraft instance = Minecraft.getInstance();
      return instance != null && instance.options != null && (Boolean)instance.options.improvedTransparency().get();
   }

   public static boolean isCameraEntityRidingBoat() {
      Minecraft instance = Minecraft.getInstance();
      return instance != null
         && instance.gameRenderer != null
         && instance.gameRenderer.mainCamera() != null
         && instance.getCameraEntity() != null
         && instance.getCameraEntity().getVehicle() instanceof AbstractBoat;
   }
}
