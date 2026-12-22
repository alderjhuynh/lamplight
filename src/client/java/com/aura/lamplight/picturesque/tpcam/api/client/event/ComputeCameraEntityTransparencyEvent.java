package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;
import net.minecraft.world.entity.Entity;

public class ComputeCameraEntityTransparencyEvent extends CancellableEvent {
   private final Entity cameraEntity;
   private final float partialTick;
   private float result = 1.0F;

   public ComputeCameraEntityTransparencyEvent(Entity cameraEntity, float partialTick) {
      this.cameraEntity = cameraEntity;
      this.partialTick = partialTick;
   }

   public Entity getCameraEntity() {
      return this.cameraEntity;
   }

   public float getPartialTick() {
      return this.partialTick;
   }

   public float getResult() {
      return this.result;
   }

   public void setResult(float result) {
      this.result = result;
   }
}
