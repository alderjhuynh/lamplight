package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;

public class ComputeTemporaryFirstPersonStateEvent extends CancellableEvent {
   private boolean result;

   public boolean getResult() {
      return this.result;
   }

   public void setResult(boolean result) {
      this.result = result;
   }
}
