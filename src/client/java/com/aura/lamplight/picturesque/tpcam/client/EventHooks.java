package com.aura.lamplight.picturesque.tpcam.client;

import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraCouplingEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraDragEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraEntityTransparencyEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraSwayEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAimStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAttackStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerInteractionStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerPickStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerRideBoatStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerUseItemStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeTargetCameraOffsetEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeTemporaryFirstPersonStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ForceVanillaPlayerInputEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.PerspectiveChangedEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.SetupCameraRotationEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.TickEvent;
import com.aura.lamplight.picturesque.tpcam.api.math.Vec2f;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

public class EventHooks {
   public static boolean isUsingItem(LivingEntity cameraEntity) {
      ComputePlayerUseItemStateEvent event = new ComputePlayerUseItemStateEvent(cameraEntity);
      event.setResult(false);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isInteracting(LivingEntity cameraEntity) {
      ComputePlayerInteractionStateEvent event = new ComputePlayerInteractionStateEvent(cameraEntity);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isAttacking(LivingEntity cameraEntity) {
      ComputePlayerAttackStateEvent event = new ComputePlayerAttackStateEvent(cameraEntity);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isPicking(LivingEntity cameraEntity) {
      ComputePlayerPickStateEvent event = new ComputePlayerPickStateEvent(cameraEntity);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isRidingBoat(LivingEntity cameraEntity, Entity vehicle) {
      ComputePlayerRideBoatStateEvent event = new ComputePlayerRideBoatStateEvent(cameraEntity, vehicle);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isAiming(LivingEntity entity) {
      ComputePlayerAimStateEvent event = new ComputePlayerAimStateEvent(entity);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isForcingCoupledCamera() {
      ComputeCameraCouplingEvent event = new ComputeCameraCouplingEvent();
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static Vec2f setupCameraRotation(LocalPlayer player, Vec2f cameraRot, Vec2f cameraRotO, Vec2f dRot, Vec2f dRotScaled) {
      SetupCameraRotationEvent event = new SetupCameraRotationEvent(player, cameraRot, cameraRotO, dRot, dRotScaled);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isForcingVanillaPlayerInput(Entity cameraEntity) {
      ForceVanillaPlayerInputEvent event = new ForceVanillaPlayerInputEvent(cameraEntity);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static float getCameraEntityAlpha(Entity entity, float partialTick) {
      ComputeCameraEntityTransparencyEvent event = new ComputeCameraEntityTransparencyEvent(entity, partialTick);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static Vec3 getTargetOffset(Vec3 defaultOffset, Camera camera, Entity cameraEntity, BlockGetter level) {
      ComputeTargetCameraOffsetEvent event = new ComputeTargetCameraOffsetEvent(defaultOffset, camera, cameraEntity, level);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static boolean isTemporaryFirstPerson() {
      ComputeTemporaryFirstPersonStateEvent event = new ComputeTemporaryFirstPersonStateEvent();
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static Vec2f getCameraSway(Entity cameraEntity, float partialTick) {
      ComputeCameraSwayEvent event = new ComputeCameraSwayEvent(cameraEntity, partialTick);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static Vec3 getCameraDrag(Camera camera, Entity cameraEntity, float partialTick) {
      ComputeCameraDragEvent event = new ComputeCameraDragEvent(camera, cameraEntity, partialTick);
      return Tpcam.getInstance().getEventBus().fire(event).getResult();
   }

   public static void onPerspectiveChanged(Perspective perspective) {
      PerspectiveChangedEvent event = new PerspectiveChangedEvent(perspective);
      Tpcam.getInstance().getEventBus().fire(event);
   }

   public static void tick() {
      TickEvent event = new TickEvent();
      Tpcam.getInstance().getEventBus().fire(event);
   }
}
