package com.aura.lamplight.picturesque.tpcam.plugin;

import com.aura.lamplight.picturesque.tpcam.api.event.IEventBus;
import com.aura.lamplight.picturesque.tpcam.api.plugin.ITpcamPlugin;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.CameraEntityDeltaMovementTickEventHandler;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputeCameraCouplingEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputeCameraDragEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputeCameraEntityTransparencyEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputeCameraSwayEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputePlayerAimStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputePlayerAttackStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputePlayerInteractionStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputePlayerPickStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputePlayerRideBoatStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputePlayerUseItemStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputeTargetCameraOffsetEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.ComputeTemporaryFirstPersonStateEventHandlerImpl;
import com.aura.lamplight.picturesque.tpcam.client.event.handler.SetupCameraRotationEventHandlerImpl;

public class BuiltinPlugin implements ITpcamPlugin {
   @Override
   public void register(IEventBus eventBus) {
      eventBus.register(ComputePlayerAimStateEventHandlerImpl.INSTANCE);
      eventBus.register(2000, SetupCameraRotationEventHandlerImpl.INSTANCE);
      eventBus.register(ComputeCameraCouplingEventHandlerImpl.INSTANCE);
      eventBus.register(1000, ComputeCameraEntityTransparencyEventHandlerImpl.INSTANCE);
      eventBus.register(1500, (com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraEntityTransparencyEventHandler) ComputeCameraEntityTransparencyEventHandlerImpl.Climbing.INSTANCE);
      eventBus.register(1500, (com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler) ComputeCameraEntityTransparencyEventHandlerImpl.Climbing.INSTANCE);
      eventBus.register(2000, (com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraEntityTransparencyEventHandler) ComputeCameraEntityTransparencyEventHandlerImpl.Aiming.INSTANCE);
      eventBus.register(2000, (com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler) ComputeCameraEntityTransparencyEventHandlerImpl.Aiming.INSTANCE);
      eventBus.register(0, ComputePlayerAttackStateEventHandlerImpl.Pre.INSTANCE);
      eventBus.register(2000, ComputePlayerAttackStateEventHandlerImpl.Post.INSTANCE);
      eventBus.register(0, ComputePlayerInteractionStateEventHandlerImpl.Pre.INSTANCE);
      eventBus.register(2000, ComputePlayerInteractionStateEventHandlerImpl.Post.INSTANCE);
      eventBus.register(0, ComputePlayerPickStateEventHandlerImpl.Pre.INSTANCE);
      eventBus.register(2000, ComputePlayerPickStateEventHandlerImpl.Post.INSTANCE);
      eventBus.register(ComputePlayerRideBoatStateEventHandlerImpl.INSTANCE);
      eventBus.register(0, ComputePlayerUseItemStateEventHandlerImpl.Pre.INSTANCE);
      eventBus.register(2000, ComputePlayerUseItemStateEventHandlerImpl.Post.INSTANCE);
      eventBus.register(-10000, ComputeTargetCameraOffsetEventHandlerImpl.CameraDistanceAttribute.INSTANCE);
      eventBus.register(-9000, ComputeTargetCameraOffsetEventHandlerImpl.CameraDistanceAttributePassenger.INSTANCE);
      eventBus.register(-8000, ComputeTargetCameraOffsetEventHandlerImpl.PassengerModifiersAndMultipliers.INSTANCE);
      eventBus.register(-7000, ComputeTargetCameraOffsetEventHandlerImpl.SprintingModifiersAndMultipliers.INSTANCE);
      eventBus.register(-6000, ComputeTargetCameraOffsetEventHandlerImpl.AimingModifiersAndMultipliers.INSTANCE);
      eventBus.register(-5000, ComputeTargetCameraOffsetEventHandlerImpl.FallFlyingModifiersAndMultipliers.INSTANCE);
      eventBus.register(-4000, ComputeTargetCameraOffsetEventHandlerImpl.ClimbingModifiersAndMultipliers.INSTANCE);
      eventBus.register(-3000, ComputeTargetCameraOffsetEventHandlerImpl.CenterWhenLookingDown.INSTANCE);
      eventBus.register(2000, ComputeTargetCameraOffsetEventHandlerImpl.DynamicOffsets.INSTANCE);
      eventBus.register(3000, ComputeTargetCameraOffsetEventHandlerImpl.EntityScale.INSTANCE);
      eventBus.register(4000, ComputeTargetCameraOffsetEventHandlerImpl.OffsetLimits.INSTANCE);
      registerTemporaryFirstPerson(eventBus, ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenAiming.INSTANCE);
      registerTemporaryFirstPerson(eventBus, ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenClimbing.INSTANCE);
      registerTemporaryFirstPerson(eventBus, ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenFallFlying.INSTANCE);
      registerTemporaryFirstPerson(eventBus, ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenInConstrainedSpace.INSTANCE);
      registerTemporaryFirstPerson(eventBus, ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenIndoors.INSTANCE);
      registerTemporaryFirstPerson(eventBus, ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenPassenger.INSTANCE);
      eventBus.register(ComputeCameraSwayEventHandlerImpl.INSTANCE);
      eventBus.register(ComputeCameraDragEventHandlerImpl.INSTANCE);
      eventBus.register(CameraEntityDeltaMovementTickEventHandler.INSTANCE);
   }

   private static void registerTemporaryFirstPerson(IEventBus eventBus, Object handler) {
      eventBus.register((com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeTemporaryFirstPersonStateEventHandler) handler);
      eventBus.register((com.aura.lamplight.picturesque.tpcam.api.client.event.handler.PerspectiveChangedEventHandler) handler);
      eventBus.register((com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler) handler);
   }
}
