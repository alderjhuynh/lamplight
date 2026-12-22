package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;
import net.minecraft.world.entity.LivingEntity;

public class ComputePlayerInteractionStateEvent extends CancellableEvent {
   private final LivingEntity cameraEntity;
   private boolean result;

   public ComputePlayerInteractionStateEvent(LivingEntity cameraEntity) {
      this.cameraEntity = cameraEntity;
   }

   public LivingEntity getCameraEntity() {
      return this.cameraEntity;
   }

   public boolean getResult() {
      return this.result;
   }

   public void setResult(boolean result) {
      this.result = result;
   }
}
