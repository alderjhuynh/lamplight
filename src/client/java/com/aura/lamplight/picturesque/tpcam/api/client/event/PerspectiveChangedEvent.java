package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.event.Event;

public class PerspectiveChangedEvent implements Event {
   private final Perspective perspective;

   public PerspectiveChangedEvent(Perspective perspective) {
      this.perspective = perspective;
   }

   public Perspective getPerspective() {
      return this.perspective;
   }
}
