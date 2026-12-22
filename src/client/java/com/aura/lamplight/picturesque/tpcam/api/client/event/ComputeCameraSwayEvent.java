package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;
import com.aura.lamplight.picturesque.tpcam.api.math.Vec2f;
import net.minecraft.world.entity.Entity;

public class ComputeCameraSwayEvent extends CancellableEvent {
   private final Entity cameraEntity;
   private final float partialTick;
   private Vec2f result = Vec2f.ZERO;

   public ComputeCameraSwayEvent(Entity cameraEntity, float partialTick) {
      this.cameraEntity = cameraEntity;
      this.partialTick = partialTick;
   }

   public Entity getCameraEntity() {
      return this.cameraEntity;
   }

   public float getPartialTick() {
      return this.partialTick;
   }

   public Vec2f getResult() {
      return this.result;
   }

   public void setResult(Vec2f result) {
      this.result = result;
   }
}
