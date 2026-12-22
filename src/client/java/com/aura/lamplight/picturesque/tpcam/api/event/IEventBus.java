package com.aura.lamplight.picturesque.tpcam.api.event;

import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraCouplingEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraDragEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraEntityTransparencyEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraSwayEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerAimStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerAttackStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerInteractionStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerPickStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerRideBoatStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerUseItemStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeTargetCameraOffsetEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeTemporaryFirstPersonStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ForceVanillaPlayerInputEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.PerspectiveChangedEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.SetupCameraRotationEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler;

public interface IEventBus {
   int DEFAULT_PRIORITY = 1000;

   void register(int var1, ComputePlayerAimStateEventHandler var2);

   default void register(ComputePlayerAimStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputeCameraCouplingEventHandler var2);

   default void register(ComputeCameraCouplingEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputeCameraEntityTransparencyEventHandler var2);

   default void register(ComputeCameraEntityTransparencyEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputePlayerAttackStateEventHandler var2);

   default void register(ComputePlayerAttackStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputePlayerInteractionStateEventHandler var2);

   default void register(ComputePlayerInteractionStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputePlayerPickStateEventHandler var2);

   default void register(ComputePlayerPickStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputePlayerRideBoatStateEventHandler var2);

   default void register(ComputePlayerRideBoatStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputePlayerUseItemStateEventHandler var2);

   default void register(ComputePlayerUseItemStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputeTargetCameraOffsetEventHandler var2);

   default void register(ComputeTargetCameraOffsetEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ForceVanillaPlayerInputEventHandler var2);

   default void register(ForceVanillaPlayerInputEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, SetupCameraRotationEventHandler var2);

   default void register(SetupCameraRotationEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputeTemporaryFirstPersonStateEventHandler var2);

   default void register(ComputeTemporaryFirstPersonStateEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputeCameraSwayEventHandler var2);

   default void register(ComputeCameraSwayEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, ComputeCameraDragEventHandler var2);

   default void register(ComputeCameraDragEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, PerspectiveChangedEventHandler var2);

   default void register(PerspectiveChangedEventHandler handler) {
      this.register(1000, handler);
   }

   void register(int var1, TickEventHandler var2);

   default void register(TickEventHandler handler) {
      this.register(1000, handler);
   }

   <T extends Event> T fire(T var1);
}
