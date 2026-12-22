package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.SetupCameraRotationEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.SetupCameraRotationEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.util.EntityHelper;

public enum SetupCameraRotationEventHandlerImpl implements SetupCameraRotationEventHandler {
   INSTANCE;

   @Override
   public void handle(SetupCameraRotationEvent event) {
      if (event.getPlayer().isPassenger()) {
         event.setResult(EntityHelper.applyPassengerRotationConstraints(event.getPlayer(), event.getResult(), event.getCameraRotO()));
      }
   }
}
