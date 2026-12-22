package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraCouplingEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraCouplingEventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

public enum ComputeCameraCouplingEventHandlerImpl implements ComputeCameraCouplingEventHandler {
   INSTANCE;

   @Override
   public void handle(ComputeCameraCouplingEvent event) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         event.setResult(player.getVehicle() instanceof AbstractMinecart);
      }
   }
}
