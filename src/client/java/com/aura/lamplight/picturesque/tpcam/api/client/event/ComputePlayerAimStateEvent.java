package com.aura.lamplight.picturesque.tpcam.api.client.event;

import com.aura.lamplight.picturesque.tpcam.api.event.CancellableEvent;
import net.minecraft.world.entity.LivingEntity;

public class ComputePlayerAimStateEvent extends CancellableEvent {
   private final LivingEntity entity;
   private boolean result;

   public ComputePlayerAimStateEvent(LivingEntity entity) {
      this.entity = entity;
   }

   public LivingEntity getEntity() {
      return this.entity;
   }

   public boolean getResult() {
      return this.result;
   }

   public void setResult(boolean result) {
      this.result = result;
   }
}
