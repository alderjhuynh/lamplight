package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcamCamera;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraSwayEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraSwayEventHandler;
import com.aura.lamplight.picturesque.tpcam.config.CameraConfig;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.minecraft.world.phys.Vec3;

public enum ComputeCameraSwayEventHandlerImpl implements ComputeCameraSwayEventHandler {
   INSTANCE;

   @Override
   public void handle(ComputeCameraSwayEvent event) {
      CameraEntityDeltaMovementTickEventHandler tickEventHandler = CameraEntityDeltaMovementTickEventHandler.INSTANCE;
      ITpcamCamera camera = ITpcam.getInstance().getCamera();
      Vec3 deltaMovementLerped = tickEventHandler.getDeltaMovementO()
         .lerp(tickEventHandler.getDeltaMovement(), event.getPartialTick())
         .yRot(camera.getYRot() * (float) (Math.PI / 180.0))
         .xRot(camera.getXRot() * (float) (Math.PI / 180.0));
      CameraConfig cameraConfig = Config.CLIENT.getCameraConfig();
      double maxVelocityX = cameraConfig.getCameraSwayXMaxVelocity() / 20.0;
      double maxVelocityZ = cameraConfig.getCameraSwayZMaxVelocity() / 20.0;
      double maxAngleX = cameraConfig.getCameraSwayXMaxAngle();
      double maxAngleZ = cameraConfig.getCameraSwayZMaxAngle();
      double swayX = Math.min(Math.abs(deltaMovementLerped.y), maxVelocityX) / maxVelocityX * maxAngleX * Math.signum(deltaMovementLerped.y);
      double swayZ = Math.min(Math.abs(deltaMovementLerped.x), maxVelocityZ) / maxVelocityZ * maxAngleZ * Math.signum(deltaMovementLerped.x);
      event.setResult(event.getResult().add((float)swayX, (float)swayZ));
   }
}
