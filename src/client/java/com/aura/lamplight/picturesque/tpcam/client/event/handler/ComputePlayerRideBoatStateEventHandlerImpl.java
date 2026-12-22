package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerRideBoatStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerRideBoatStateEventHandler;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public enum ComputePlayerRideBoatStateEventHandlerImpl implements ComputePlayerRideBoatStateEventHandler {
   INSTANCE;

   @Override
   public void handle(ComputePlayerRideBoatStateEvent event) {
      if (event.getVehicle() instanceof AbstractBoat) {
         event.setResult(true);
      }
   }
}
