package com.aura.lamplight.picturesque.tpcam.api.config;

import com.aura.lamplight.picturesque.tpcam.api.client.gui.MapOverlayAnchor;

public interface IGuiConfig {
   boolean isMapOverlayEnabled();

   MapOverlayAnchor getMapOverlayAnchor();

   int getMapOverlayScale();

   int getMapOverlayInsetTop();

   int getMapOverlayInsetRight();

   int getMapOverlayInsetBottom();

   int getMapOverlayInsetLeft();
}
