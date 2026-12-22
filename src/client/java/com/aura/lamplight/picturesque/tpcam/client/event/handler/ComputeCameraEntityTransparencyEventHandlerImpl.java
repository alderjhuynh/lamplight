package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeCameraEntityTransparencyEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.TickEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeCameraEntityTransparencyEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public enum ComputeCameraEntityTransparencyEventHandlerImpl implements ComputeCameraEntityTransparencyEventHandler {
   INSTANCE;

   private static final float MIN_CAMERA_ENTITY_ALPHA = 0.15F;

   @Override
   public void handle(ComputeCameraEntityTransparencyEvent event) {
      Entity entity = event.getCameraEntity();
      if (!entity.isSpectator()) {
         ITpcam instance = ITpcam.getInstance();
         Vec3 renderOffset = instance.getCamera().getRenderOffset();
         Vec3 offset = instance.getClientConfig().getCameraConfig().getOffset();
         float alphaX = (float)Mth.clamp(Math.abs(renderOffset.x()) / Math.min(Math.abs(offset.x()), entity.getBbWidth() / 2.0), 0.0, 1.0);
         float alphaY = 0.0F;
         if (renderOffset.y() > 0.0) {
            alphaY = (float)Mth.clamp(renderOffset.y() / Math.min(offset.y(), entity.getBbHeight() - entity.getEyeHeight()), 0.0, 1.0);
         } else if (renderOffset.y() < 0.0) {
            alphaY = (float)Mth.clamp(renderOffset.y() / Math.min(offset.y(), entity.getEyeHeight()), 0.0, 1.0);
         }

         float alphaXY = 1.0F;
         if (alphaX < 1.0F || alphaY < 1.0F) {
            alphaXY = (float)Math.sqrt(alphaX * alphaX + alphaY * alphaY);
         }

         float alphaZ = 1.0F - easeOutCirc((float)Mth.clamp(1.0 - Math.abs(renderOffset.z()) / Math.min(entity.getBbHeight(), offset.z()), 0.0, 1.0));
         float result = Mth.clamp(Math.min(alphaXY, alphaZ), 0.15F, 1.0F);
         if (result < event.getResult()) {
            event.setResult(result);
         }
      }
   }

   private static float easeOutCirc(float x) {
      return (float)Math.sqrt(1.0 - Math.pow(x - 1.0, 2.0));
   }

   public enum Aiming implements ComputeCameraEntityTransparencyEventHandler, TickEventHandler {
      INSTANCE;

      private static final int TRANSITION_TICK_COUNT = 5;
      private int aimingTicks;
      private int aimingTicksO;

      @Override
      public void handle(TickEvent event) {
         if (Config.CLIENT.getPlayerConfig().isPlayerTransparentWhenAiming()) {
            this.aimingTicksO = this.aimingTicks;
            if (ITpcam.getInstance().isAiming()) {
               if (this.aimingTicks < 5) {
                  this.aimingTicks++;
               }
            } else if (this.aimingTicks > 0) {
               this.aimingTicks--;
            }
         }
      }

      @Override
      public void handle(ComputeCameraEntityTransparencyEvent event) {
         if (Config.CLIENT.getPlayerConfig().isPlayerTransparentWhenAiming()) {
            float f = (5.0F - Mth.lerp(event.getPartialTick(), this.aimingTicksO, this.aimingTicks)) / 5.0F;
            float result = 0.15F + 0.85F * f;
            if (result < event.getResult()) {
               event.setResult(result);
            }
         }
      }
   }

   public enum Climbing implements ComputeCameraEntityTransparencyEventHandler, TickEventHandler {
      INSTANCE;

      private static final int OPAQUE_TICK_COUNT = 5;
      private int opaqueTicks;

      @Override
      public void handle(TickEvent event) {
         if (!Config.CLIENT.getPlayerConfig().isPlayerTransparentWhenClimbing()) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection == null || connection.getLevel() == null) {
               return;
            }

            if (Minecraft.getInstance().getCameraEntity() instanceof LivingEntity living && living.onClimbable()) {
               this.opaqueTicks = 5;
            } else if (this.opaqueTicks > 0) {
               this.opaqueTicks--;
            }
         }
      }

      @Override
      public void handle(ComputeCameraEntityTransparencyEvent event) {
         if (!Config.CLIENT.getPlayerConfig().isPlayerTransparentWhenClimbing() && this.opaqueTicks > 0) {
            event.setResult(1.0F);
         }
      }
   }
}
