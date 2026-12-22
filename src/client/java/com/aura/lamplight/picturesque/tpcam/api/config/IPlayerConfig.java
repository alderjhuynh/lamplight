package com.aura.lamplight.picturesque.tpcam.api.config;

import com.aura.lamplight.picturesque.tpcam.api.client.TurningMode;

public interface IPlayerConfig {
   double getHidePlayerWhenLookingUpAngle();

   boolean isPlayerTransparencyEnabled();

   boolean isPlayerTransparentWhenAiming();

   boolean isPlayerTransparentWhenClimbing();

   TurningMode getTurningModeWhenUsingItem();

   TurningMode getTurningModeWhenAttacking();

   TurningMode getTurningModeWhenInteracting();

   TurningMode getTurningModeWhenPicking();

   int getTurningLockTime();

   double getTurningSpeedMultiplier();

   boolean isPlayerXRotTurningWithCamera();

   boolean isPlayerXRotTurningToCamera();

   boolean isPlayerYRotTurningWithCamera();

   double getPlayerYRotTurnAngleLimit();
}
