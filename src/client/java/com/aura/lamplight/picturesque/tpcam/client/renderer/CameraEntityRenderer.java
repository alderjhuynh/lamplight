package com.aura.lamplight.picturesque.tpcam.client.renderer;

import com.aura.lamplight.picturesque.tpcam.api.client.renderer.ICameraEntityRenderer;
import com.aura.lamplight.picturesque.tpcam.api.util.EntityHelper;
import com.aura.lamplight.picturesque.tpcam.client.EventHooks;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.client.TpcamCamera;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.util.Util;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;

public class CameraEntityRenderer implements ICameraEntityRenderer {
   private final Tpcam instance;
   private float cameraEntityAlpha = 1.0F;
   private boolean isRenderingCameraEntity;
   private EntityRenderState cameraEntityRenderState;

   public CameraEntityRenderer(Tpcam instance) {
      this.instance = instance;
   }

   public boolean preRenderCameraEntity(Entity entity, float partialTick) {
      if (this.isCameraEntityRenderingSkipped(entity)) {
         return true;
      }

      if (this.instance.isTpcam() && Config.CLIENT.getPlayerConfig().isPlayerTransparencyEnabled()) {
         this.cameraEntityAlpha = EventHooks.getCameraEntityAlpha(entity, partialTick);
      } else {
         this.cameraEntityAlpha = 1.0F;
      }

      this.isRenderingCameraEntity = true;
      return false;
   }

   public void postRenderCameraEntity(Entity entity, float partialTick) {
      this.isRenderingCameraEntity = false;
   }

   private boolean isCameraEntityRenderingSkipped(Entity cameraEntity) {
      if (this.instance.isTpcam() && !cameraEntity.isSpectator()) {
         TpcamCamera camera = this.instance.getCamera();
         if (camera.isInsideEntity(cameraEntity)) {
            return true;
         } else {
            return camera.isLookingUp() ? true : EntityHelper.isScoping(cameraEntity);
         }
      } else {
         return false;
      }
   }

   public int applyCameraEntityAlphaContextAware(int color) {
      return this.isRenderingCameraEntity ? this.applyCameraEntityAlpha(color) : color;
   }

   public int applyCameraEntityAlpha(int color) {
      int cameraEntityAlpha = this.getCameraEntityAlphaAsInt();
      int alpha = ARGB.alpha(color);
      return cameraEntityAlpha < alpha ? ARGB.transparent(color) + (cameraEntityAlpha << 24) : color;
   }

   public EntityRenderState getCameraEntityRenderState() {
      return this.cameraEntityRenderState;
   }

   public void setCameraEntityRenderState(EntityRenderState cameraEntityRenderState) {
      this.cameraEntityRenderState = cameraEntityRenderState;
   }

   public boolean isEntityTransparentPlayer(LivingEntityRenderState state) {
      if (state.isInvisibleToPlayer) {
         return false;
      } else if (!this.instance.isTpcam() || !Config.CLIENT.getPlayerConfig().isPlayerTransparencyEnabled()) {
         return false;
      } else {
         return state != this.cameraEntityRenderState ? false : !Util.isCameraEntityRidingBoat();
      }
   }

   @Override
   public boolean isRenderingCameraEntity() {
      return this.isRenderingCameraEntity;
   }

   @Override
   public float getCameraEntityAlpha() {
      return this.cameraEntityAlpha;
   }

   @Override
   public int getCameraEntityAlphaAsInt() {
      return ARGB.as8BitChannel(this.cameraEntityAlpha);
   }
}
