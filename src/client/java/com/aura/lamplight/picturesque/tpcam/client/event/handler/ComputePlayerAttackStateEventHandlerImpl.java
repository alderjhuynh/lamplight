package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAttackStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerAttackStateEventHandler;
import net.minecraft.client.Minecraft;

public class ComputePlayerAttackStateEventHandlerImpl {
   public enum Post implements ComputePlayerAttackStateEventHandler {
      INSTANCE;

      @Override
      public void handle(ComputePlayerAttackStateEvent event) {
         if (event.getCameraEntity().isFallFlying()) {
            event.setResult(false);
         }
      }
   }

   public enum Pre implements ComputePlayerAttackStateEventHandler {
      INSTANCE;

      @Override
      public void handle(ComputePlayerAttackStateEvent event) {
         if (Minecraft.getInstance().options.keyAttack.isDown()) {
            event.setResult(true);
         }
      }
   }
}
