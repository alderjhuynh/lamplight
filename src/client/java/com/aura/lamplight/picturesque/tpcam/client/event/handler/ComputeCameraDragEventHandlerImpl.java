package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraDragEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraDragEventHandler;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.minecraft.world.phys.Vec3;

public enum ComputeCameraDragEventHandlerImpl implements ComputeCameraDragEventHandler {
   INSTANCE;

   @Override
   public void handle(ComputeCameraDragEvent event) {
      CameraEntityDeltaMovementTickEventHandler tickEventHandler = CameraEntityDeltaMovementTickEventHandler.INSTANCE;
      Vec3 deltaMovementLerped = tickEventHandler.getDeltaMovementO()
         .lerp(tickEventHandler.getDeltaMovement(), event.getPartialTick())
         .multiply(Config.CLIENT.getCameraConfig().getCameraDragMultipliers())
         .yRot(event.getCamera().yRot() * (float) (Math.PI / 180.0))
         .xRot(event.getCamera().xRot() * (float) (Math.PI / 180.0));
      Vec3 drag = new Vec3(-deltaMovementLerped.x, -deltaMovementLerped.y, deltaMovementLerped.z);
      event.setResult(event.getResult().add(drag));
   }
}
