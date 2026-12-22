package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.CrosshairType;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerInteractionStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputePlayerInteractionStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickVector;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public class ComputePlayerInteractionStateEventHandlerImpl {
   public enum Post implements ComputePlayerInteractionStateEventHandler {
      INSTANCE;

      @Override
      public void handle(ComputePlayerInteractionStateEvent event) {
         if (event.getCameraEntity().isFallFlying()) {
            event.setResult(false);
         } else if (Config.CLIENT.getObjectPickerConfig().getPickVector() == PickVector.PLAYER
            && Config.CLIENT.getCrosshairConfig().getCrosshairType() == CrosshairType.DYNAMIC) {
            event.setResult(false);
         }
      }
   }

   public enum Pre implements ComputePlayerInteractionStateEventHandler {
      INSTANCE;

      @Override
      public void handle(ComputePlayerInteractionStateEvent event) {
         if (Minecraft.getInstance().options.keyUse.isDown() && !event.getCameraEntity().isUsingItem()) {
            HitResult hitResult = Minecraft.getInstance().hitResult;
            if (hitResult != null && hitResult.getType() != Type.MISS) {
               event.setResult(true);
            }
         }
      }
   }
}
