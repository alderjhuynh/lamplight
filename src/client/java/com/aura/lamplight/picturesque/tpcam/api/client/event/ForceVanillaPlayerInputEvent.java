package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;
import net.minecraft.world.entity.Entity;

public class ForceVanillaPlayerInputEvent extends CancellableEvent {
   private final Entity cameraEntity;
   private boolean result;

   public ForceVanillaPlayerInputEvent(Entity cameraEntity) {
      this.cameraEntity = cameraEntity;
   }

   public Entity getCameraEntity() {
      return this.cameraEntity;
   }

   public boolean getResult() {
      return this.result;
   }

   public void setResult(boolean result) {
      this.result = result;
   }
}
