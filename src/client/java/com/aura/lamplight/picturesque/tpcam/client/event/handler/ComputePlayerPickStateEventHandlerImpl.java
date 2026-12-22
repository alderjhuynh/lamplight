package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerPickStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerPickStateEventHandler;
import net.minecraft.client.Minecraft;

public class ComputePlayerPickStateEventHandlerImpl {
   public enum Post implements ComputePlayerPickStateEventHandler {
      INSTANCE;

      @Override
      public void handle(ComputePlayerPickStateEvent event) {
         if (event.getCameraEntity().isFallFlying()) {
            event.setResult(false);
         }
      }
   }

   public enum Pre implements ComputePlayerPickStateEventHandler {
      INSTANCE;

      @Override
      public void handle(ComputePlayerPickStateEvent event) {
         if (Minecraft.getInstance().options.keyPickItem.isDown()) {
            event.setResult(true);
         }
      }
   }
}
