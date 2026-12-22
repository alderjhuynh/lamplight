package com.aura.lamplight.picturesque.tpcam.api.config;

import com.aura.lamplight.picturesque.tpcam.api.client.CrosshairType;
import com.aura.lamplight.picturesque.tpcam.api.client.CrosshairVisibility;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import java.util.List;

public interface ICrosshairConfig {
   CrosshairVisibility getCrosshairVisibility(Perspective var1);

   CrosshairType getCrosshairType();

   List<? extends String> getAdaptiveCrosshairHoldItems();

   List<? extends String> getAdaptiveCrosshairUseItems();

   List<? extends String> getAdaptiveCrosshairHoldItemAnimations();

   List<? extends String> getAdaptiveCrosshairUseItemAnimations();

   List<? extends String> getAdaptiveCrosshairHoldItemDefaultComponents();

   List<? extends String> getAdaptiveCrosshairUseItemDefaultComponents();

   List<? extends String> getAdaptiveCrosshairHoldItemComponents();

   List<? extends String> getAdaptiveCrosshairUseItemComponents();

   boolean isObstructionIndicatorEnabled();

   boolean isObstructionIndicatorOnlyShownWhenAiming();

   int getObstructionIndicatorMinDistanceToCrosshair();

   double getObstructionIndicatorMaxDistanceToObstruction();
}
