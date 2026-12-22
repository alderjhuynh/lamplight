package com.aura.lamplight.picturesque.tpcam.api.config;

import com.aura.lamplight.picturesque.tpcam.api.client.CameraDistanceAttributeMode;
import com.aura.lamplight.picturesque.tpcam.api.client.ViewBobbingMode;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public interface ICameraConfig {
   double getOffsetX();

   double getOffsetY();

   double getOffsetZ();

   @NotNull
   default Vec3 getOffset() {
      return new Vec3(this.getOffsetX(), this.getOffsetY(), this.getOffsetZ());
   }

   List<Double> getOffsetXPresets();

   List<Double> getOffsetYPresets();

   List<Double> getOffsetZPresets();

   double getMinOffsetX();

   double getMinOffsetY();

   double getMinOffsetZ();

   @NotNull
   default Vec3 getMinOffset() {
      return new Vec3(this.getMinOffsetX(), this.getMinOffsetY(), this.getMinOffsetZ());
   }

   double getMaxOffsetX();

   double getMaxOffsetY();

   double getMaxOffsetZ();

   @NotNull
   default Vec3 getMaxOffset() {
      return new Vec3(this.getMaxOffsetX(), this.getMaxOffsetY(), this.getMaxOffsetZ());
   }

   boolean isOffsetXUnlimited();

   boolean isOffsetYUnlimited();

   boolean isOffsetZUnlimited();

   double getPassengerOffsetXMultiplier();

   double getPassengerOffsetYMultiplier();

   double getPassengerOffsetZMultiplier();

   @NotNull
   default Vec3 getPassengerOffsetMultipliers() {
      return new Vec3(this.getPassengerOffsetXMultiplier(), this.getPassengerOffsetYMultiplier(), this.getPassengerOffsetZMultiplier());
   }

   double getSprintOffsetXMultiplier();

   double getSprintOffsetYMultiplier();

   double getSprintOffsetZMultiplier();

   @NotNull
   default Vec3 getSprintOffsetMultipliers() {
      return new Vec3(this.getSprintOffsetXMultiplier(), this.getSprintOffsetYMultiplier(), this.getSprintOffsetZMultiplier());
   }

   double getAimingOffsetXMultiplier();

   double getAimingOffsetYMultiplier();

   double getAimingOffsetZMultiplier();

   @NotNull
   default Vec3 getAimingOffsetMultipliers() {
      return new Vec3(this.getAimingOffsetXMultiplier(), this.getAimingOffsetYMultiplier(), this.getAimingOffsetZMultiplier());
   }

   double getFallFlyingOffsetXMultiplier();

   double getFallFlyingOffsetYMultiplier();

   double getFallFlyingOffsetZMultiplier();

   @NotNull
   default Vec3 getFallFlyingMultipliers() {
      return new Vec3(this.getFallFlyingOffsetXMultiplier(), this.getFallFlyingOffsetYMultiplier(), this.getFallFlyingOffsetZMultiplier());
   }

   double getClimbingOffsetXMultiplier();

   double getClimbingOffsetYMultiplier();

   double getClimbingOffsetZMultiplier();

   @NotNull
   default Vec3 getClimbingMultipliers() {
      return new Vec3(this.getClimbingOffsetXMultiplier(), this.getClimbingOffsetYMultiplier(), this.getClimbingOffsetZMultiplier());
   }

   double getPassengerOffsetXModifier();

   double getPassengerOffsetYModifier();

   double getPassengerOffsetZModifier();

   @NotNull
   default Vec3 getPassengerOffsetModifiers() {
      return new Vec3(this.getPassengerOffsetXModifier(), this.getPassengerOffsetYModifier(), this.getPassengerOffsetZModifier());
   }

   double getSprintOffsetXModifier();

   double getSprintOffsetYModifier();

   double getSprintOffsetZModifier();

   @NotNull
   default Vec3 getSprintOffsetModifiers() {
      return new Vec3(this.getSprintOffsetXModifier(), this.getSprintOffsetYModifier(), this.getSprintOffsetZModifier());
   }

   double getAimingOffsetXModifier();

   double getAimingOffsetYModifier();

   double getAimingOffsetZModifier();

   @NotNull
   default Vec3 getAimingOffsetModifiers() {
      return new Vec3(this.getAimingOffsetXModifier(), this.getAimingOffsetYModifier(), this.getAimingOffsetZModifier());
   }

   double getFallFlyingOffsetXModifier();

   double getFallFlyingOffsetYModifier();

   double getFallFlyingOffsetZModifier();

   @NotNull
   default Vec3 getFallFlyingOffsetModifiers() {
      return new Vec3(this.getFallFlyingOffsetXModifier(), this.getFallFlyingOffsetYModifier(), this.getFallFlyingOffsetZModifier());
   }

   double getClimbingOffsetXModifier();

   double getClimbingOffsetYModifier();

   double getClimbingOffsetZModifier();

   @NotNull
   default Vec3 getClimbingOffsetModifiers() {
      return new Vec3(this.getClimbingOffsetXModifier(), this.getClimbingOffsetYModifier(), this.getClimbingOffsetZModifier());
   }

   CameraDistanceAttributeMode getCameraDistanceAttributeMode();

   double keepCameraOutOfHeadMultiplier();

   double getCameraStepSize();

   double getCameraTransitionSpeedMultiplier();

   double getCenterCameraWhenLookingDownAngle();

   boolean isOffsetDynamic();

   boolean isIgnoringBlockPillars();

   boolean isCameraDecoupled();

   boolean isCameraOrientedOnTeleport();

   boolean isFovOverrideEnabled();

   float getFovOverride();

   ViewBobbingMode getViewBobbingMode();

   boolean isCameraTurningWithPlayer();

   int getCameraTurningWithPlayerDelay();

   List<? extends String> getNonCollidableBlocks();

   double getCameraDragXMultiplier();

   double getCameraDragYMultiplier();

   double getCameraDragZMultiplier();

   @NotNull
   default Vec3 getCameraDragMultipliers() {
      return new Vec3(this.getCameraDragXMultiplier(), this.getCameraDragYMultiplier(), this.getCameraDragZMultiplier());
   }

   double getCameraSwayXMaxAngle();

   double getCameraSwayZMaxAngle();

   double getCameraSwayXMaxVelocity();

   double getCameraSwayZMaxVelocity();
}
