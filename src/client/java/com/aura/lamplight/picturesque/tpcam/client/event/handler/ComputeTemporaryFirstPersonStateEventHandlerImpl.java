package com.aura.lamplight.picturesque.tpcam.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcamCamera;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputeTemporaryFirstPersonStateEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.PerspectiveChangedEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.TickEvent;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.ComputeTemporaryFirstPersonStateEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.PerspectiveChangedEventHandler;
import com.aura.lamplight.picturesque.tpcam.api.client.event.handler.TickEventHandler;
import com.aura.lamplight.picturesque.tpcam.client.TpcamCamera;
import com.aura.lamplight.picturesque.tpcam.config.CameraConfig;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.config.PerspectiveConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ComputeTemporaryFirstPersonStateEventHandlerImpl {
   private abstract static class AbstractTemporaryFirstPersonStateHandler
      implements ComputeTemporaryFirstPersonStateEventHandler,
      PerspectiveChangedEventHandler,
      TickEventHandler {
      private boolean isTemporaryFirstPersonActive;
      private int minimumTimeRemaining;
      private int additionalTimeRemaining;
      private int cooldownTimeRemaining;

      @Override
      public void handle(ComputeTemporaryFirstPersonStateEvent event) {
         if (!event.getResult()) {
            event.setResult(
               (this.isTemporaryFirstPersonActive || this.additionalTimeRemaining > 0 || this.minimumTimeRemaining > 0) && this.cooldownTimeRemaining == 0
            );
         }
      }

      @Override
      public void handle(TickEvent event) {
         if (this.isEnabled()) {
            this.isTemporaryFirstPersonActive = this.isTemporaryFirstPersonActive();
            if (this.isTemporaryFirstPersonActive) {
               this.additionalTimeRemaining = this.getAdditionalTime();
            } else if (this.additionalTimeRemaining > 0) {
               this.additionalTimeRemaining--;
            }

            if (this.minimumTimeRemaining > 0) {
               this.minimumTimeRemaining--;
            }

            if (this.cooldownTimeRemaining > 0) {
               this.cooldownTimeRemaining--;
            }
         } else {
            this.isTemporaryFirstPersonActive = false;
            this.additionalTimeRemaining = 0;
            this.cooldownTimeRemaining = 0;
            this.minimumTimeRemaining = 0;
         }
      }

      @Override
      public void handle(PerspectiveChangedEvent event) {
         if (ITpcam.getInstance().isTemporaryFirstPerson()) {
            if (event.getPerspective() != Perspective.FIRST_PERSON) {
               this.cooldownTimeRemaining = this.getCooldownTime();
               this.additionalTimeRemaining = 0;
               this.minimumTimeRemaining = 0;
            } else if (this.isTemporaryFirstPersonActive) {
               this.minimumTimeRemaining = this.getMinimumTime();
            }
         }
      }

      protected abstract boolean isEnabled();

      protected abstract boolean isTemporaryFirstPersonActive();

      protected abstract int getMinimumTime();

      protected int getCooldownTime() {
         return 0;
      }

      protected abstract int getAdditionalTime();
   }

   public static class WhenAiming extends ComputeTemporaryFirstPersonStateEventHandlerImpl.AbstractTemporaryFirstPersonStateHandler {
      public static final ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenAiming INSTANCE = new ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenAiming();

      private WhenAiming() {
      }

      @Override
      protected boolean isEnabled() {
         return Config.CLIENT.getPerspectiveConfig().isTemporaryFirstPersonWhenAimingEnabled();
      }

      @Override
      protected boolean isTemporaryFirstPersonActive() {
         return ITpcam.getInstance().isAiming();
      }

      @Override
      protected int getMinimumTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenAimingMinimumTime();
      }

      @Override
      protected int getAdditionalTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenAimingAdditionalTime();
      }
   }

   public static class WhenClimbing extends ComputeTemporaryFirstPersonStateEventHandlerImpl.AbstractTemporaryFirstPersonStateHandler {
      public static final ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenClimbing INSTANCE = new ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenClimbing();

      private WhenClimbing() {
      }

      @Override
      protected boolean isEnabled() {
         return Config.CLIENT.getPerspectiveConfig().isTemporaryFirstPersonWhenClimbingEnabled();
      }

      @Override
      protected boolean isTemporaryFirstPersonActive() {
         return Minecraft.getInstance().getCameraEntity() instanceof LivingEntity living ? living.onClimbable() : false;
      }

      @Override
      protected int getMinimumTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenClimbingMinimumTime();
      }

      @Override
      protected int getAdditionalTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenClimbingAdditionalTime();
      }
   }

   public static class WhenFallFlying extends ComputeTemporaryFirstPersonStateEventHandlerImpl.AbstractTemporaryFirstPersonStateHandler {
      public static final ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenFallFlying INSTANCE = new ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenFallFlying();

      private WhenFallFlying() {
      }

      @Override
      protected boolean isEnabled() {
         return Config.CLIENT.getPerspectiveConfig().isTemporaryFirstPersonWhenFallFlyingEnabled();
      }

      @Override
      protected boolean isTemporaryFirstPersonActive() {
         return Minecraft.getInstance().getCameraEntity() instanceof LivingEntity living ? living.isFallFlying() : false;
      }

      @Override
      protected int getMinimumTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenFallFlyingMinimumTime();
      }

      @Override
      protected int getAdditionalTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenFallFlyingAdditionalTime();
      }
   }

   public static class WhenInConstrainedSpace extends ComputeTemporaryFirstPersonStateEventHandlerImpl.AbstractTemporaryFirstPersonStateHandler {
      public static final ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenInConstrainedSpace INSTANCE = new ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenInConstrainedSpace();

      private WhenInConstrainedSpace() {
      }

      @Override
      protected boolean isEnabled() {
         return Config.CLIENT.getPerspectiveConfig().isTemporaryFirstPersonWhenInConstrainedSpaceEnabled();
      }

      @Override
      protected boolean isTemporaryFirstPersonActive() {
         ITpcamCamera camera = ITpcam.getInstance().getCamera();
         PerspectiveConfig perspectiveConfig = Config.CLIENT.getPerspectiveConfig();
         CameraConfig cameraConfig = Config.CLIENT.getCameraConfig();
         double thresholdX = Math.min(
            perspectiveConfig.getTemporaryFirstPersonWhenInConstrainedSpaceOffsetXThreshold(), Math.abs(cameraConfig.getOffsetX()) - 1.0E-4
         );
         double renderOffsetX = Math.abs(camera.getRenderOffset().x);
         if (renderOffsetX < thresholdX) {
            return true;
         }

         double thresholdY = Math.min(
            perspectiveConfig.getTemporaryFirstPersonWhenInConstrainedSpaceOffsetYThreshold(), Math.abs(cameraConfig.getOffsetY()) - 1.0E-4
         );
         double renderOffsetY = Math.abs(camera.getRenderOffset().y);
         if (renderOffsetY < thresholdY) {
            return true;
         }

         double thresholdZ = Math.min(
            perspectiveConfig.getTemporaryFirstPersonWhenInConstrainedSpaceOffsetZThreshold(), Math.abs(cameraConfig.getOffsetZ()) - 1.0E-4
         );
         double renderOffsetZ = Math.abs(camera.getRenderOffset().z);
         return renderOffsetZ < thresholdZ;
      }

      @Override
      protected int getMinimumTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenInConstrainedSpaceMinimumTime();
      }

      @Override
      protected int getCooldownTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenInConstrainedSpaceCooldownTime();
      }

      @Override
      protected int getAdditionalTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenInConstrainedSpaceAdditionalTime();
      }
   }

   public static class WhenIndoors extends ComputeTemporaryFirstPersonStateEventHandlerImpl.AbstractTemporaryFirstPersonStateHandler {
      public static final ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenIndoors INSTANCE = new ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenIndoors();

      private WhenIndoors() {
      }

      @Override
      protected boolean isEnabled() {
         return Config.CLIENT.getPerspectiveConfig().isTemporaryFirstPersonWhenIndoorsEnabled();
      }

      @Override
      protected boolean isTemporaryFirstPersonActive() {
         Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
         if (cameraEntity != null) {
            int ceilingRadius = Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenIndoorsCeilingSize().getRadius();
            int ceilingHeight = Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenIndoorsMaxCeilingHeight();
            Level level = cameraEntity.level();
            BlockPos eyePos = BlockPos.containing(cameraEntity.getEyePosition(1.0F));
            int minX = eyePos.getX() - ceilingRadius;
            int maxX = eyePos.getX() + ceilingRadius + 1;
            int minY = eyePos.getY();
            int maxY = ceilingHeight == 0 ? level.getMaxY() : minY + ceilingHeight;
            int minZ = eyePos.getZ() - ceilingRadius;
            int maxZ = eyePos.getZ() + ceilingRadius + 1;
            if (minY <= maxY) {
               return hasCeiling(level, minX, minY, minZ, maxX, maxY, maxZ);
            }
         }

         return false;
      }

      private static boolean hasCeiling(Level level, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
         for (int x = minX; x < maxX; x++) {
            for (int z = minZ; z < maxZ; z++) {
               if (!hasColumnCollision(level, x, z, minY, maxY)) {
                  return false;
               }
            }
         }

         return true;
      }

      private static boolean hasColumnCollision(Level level, int x, int z, int minY, int maxY) {
         for (int y = minY; y <= maxY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState blockState = level.getBlockState(pos);
            if (hasCollision(blockState, level, pos)) {
               return true;
            }
         }

         return false;
      }

      private static boolean hasCollision(BlockState blockState, Level level, BlockPos pos) {
         return !blockState.isAir() && !blockState.getCollisionShape(level, pos).isEmpty() && !TpcamCamera.hasNoCollision(blockState, level, pos);
      }

      @Override
      protected int getMinimumTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenIndoorsMinimumTime();
      }

      @Override
      protected int getCooldownTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenIndoorsCooldownTime();
      }

      @Override
      protected int getAdditionalTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenIndoorsAdditionalTime();
      }
   }

   public static class WhenPassenger extends ComputeTemporaryFirstPersonStateEventHandlerImpl.AbstractTemporaryFirstPersonStateHandler {
      public static final ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenPassenger INSTANCE = new ComputeTemporaryFirstPersonStateEventHandlerImpl.WhenPassenger();

      private WhenPassenger() {
      }

      @Override
      protected boolean isEnabled() {
         return Config.CLIENT.getPerspectiveConfig().isTemporaryFirstPersonWhenPassengerEnabled();
      }

      @Override
      protected boolean isTemporaryFirstPersonActive() {
         Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
         return cameraEntity != null ? cameraEntity.isPassenger() : false;
      }

      @Override
      protected int getMinimumTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenPassengerMinimumTime();
      }

      @Override
      protected int getAdditionalTime() {
         return Config.CLIENT.getPerspectiveConfig().getTemporaryFirstPersonWhenPassengerAdditionalTime();
      }
   }
}
