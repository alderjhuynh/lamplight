package com.aura.lamplight.picturesque.tpcam.api.client;

import com.aura.lamplight.picturesque.tpcam.api.client.renderer.ICameraEntityRenderer;
import com.aura.lamplight.picturesque.tpcam.api.client.renderer.ICrosshairRenderer;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.IObjectPicker;
import com.aura.lamplight.picturesque.tpcam.api.config.IClientConfig;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;

public interface ITpcam {
   ITpcamCamera getCamera();

   ICameraEntityRenderer getCameraEntityRenderer();

   ICrosshairRenderer getCrosshairRenderer();

   IObjectPicker getObjectPicker();

   IClientConfig getClientConfig();

   boolean isTpcam();

   boolean isAiming();

   boolean isCameraDecoupled();

   boolean isFreeLooking();

   boolean isTemporaryFirstPerson();

   void changePerspective(Perspective var1);

   void togglePerspective();

   void toggleCameraCoupling();

   void swapShoulder();

   boolean isLookFollowingCrosshairTarget();

   void resetState();

   static ITpcam getInstance() {
      return Tpcam.getInstance();
   }
}
