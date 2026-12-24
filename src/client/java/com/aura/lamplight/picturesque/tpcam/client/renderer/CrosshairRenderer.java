package com.aura.lamplight.picturesque.tpcam.client.renderer;

import com.aura.lamplight.folio.client.EyeCrosshairClient;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.client.renderer.ICrosshairRenderer;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import com.aura.lamplight.picturesque.tpcam.api.math.Vec2f;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.config.CrosshairConfig;
import com.aura.lamplight.picturesque.tpcam.config.ObjectPickerConfig;
import com.aura.lamplight.client.mixin.picturesque.tpcam.HudAccessor;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public class CrosshairRenderer implements ICrosshairRenderer {
   private static final Identifier OBSTRUCTION_INDICATOR_SPRITE = Identifier.fromNamespaceAndPath("lamplight", "hud/obstruction_indicator");
   private static final Identifier OBSTRUCTED_CROSSHAIR_SPRITE = Identifier.fromNamespaceAndPath("lamplight", "hud/obstructed_crosshair");
   private static final Identifier OBSTRUCTED_CROSSHAIR_CROSS_SPRITE = Identifier.fromNamespaceAndPath("lamplight", "hud/obstructed_crosshair_cross");
   private final Tpcam instance;
   private Vec2f crosshairOffset;
   private boolean isCrosshairDynamic;
   private boolean isCrosshairVisible;
   private boolean isCustomCrosshairActive;
   private boolean isObstructionCrosshairVisible;
   private boolean isObstructionIndicatorVisible;

   public CrosshairRenderer(Tpcam instance) {
      this.instance = instance;
      this.init();
   }

   private void init() {
      this.crosshairOffset = null;
      this.isCrosshairDynamic = false;
      this.isCrosshairVisible = true;
      this.isCustomCrosshairActive = false;
      this.isObstructionCrosshairVisible = false;
      this.isObstructionIndicatorVisible = false;
   }

   public void renderTick(Camera camera, Matrix4fc modelViewMatrix, Matrix4f projectionMatrix, float partialTick) {
      Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
      this.isCrosshairDynamic = computeIsCrosshairDynamic(this.instance, cameraEntity);
      this.crosshairOffset = computeCrosshairOffset(this.instance, camera, modelViewMatrix, projectionMatrix, this.isCrosshairDynamic, partialTick);
      this.isCrosshairVisible = computeIsCrosshairVisible(this.instance, this.crosshairOffset, this.isCrosshairDynamic);
      this.isObstructionIndicatorVisible = computeIsObstructionIndicatorVisible(this.instance, this.crosshairOffset, this.isCrosshairDynamic);
      this.isCustomCrosshairActive = EyeCrosshairClient.replacementActive();
      this.isObstructionCrosshairVisible = !this.isCustomCrosshairActive
         && computeIsObstructionCrosshairVisible(this.instance, this.isObstructionIndicatorVisible);
   }

   public void preRenderCrosshair(GuiGraphicsExtractor guiGraphics) {
      if (this.isCrosshairDynamic || this.isObstructionCrosshairVisible) {
         this.setupPoseStack(guiGraphics.pose());
      }
   }

   public void postRenderCrosshair(GuiGraphicsExtractor guiGraphics) {
      if (this.isCrosshairDynamic || this.isObstructionCrosshairVisible) {
         this.resetPoseStack(guiGraphics.pose());
      }

      if (this.isObstructionCrosshairVisible) {
         this.renderObstructionCrosshair(guiGraphics);
      } else if (this.isObstructionIndicatorVisible) {
         this.setupPoseStack(guiGraphics.pose());
         this.renderObstructionIndicator(guiGraphics);
         this.resetPoseStack(guiGraphics.pose());
      }
   }

   private void setupPoseStack(Matrix3x2fStack poseStack) {
      if (this.crosshairOffset != null) {
         poseStack.pushMatrix();
         poseStack.translate(this.crosshairOffset.x(), -this.crosshairOffset.y());
      }
   }

   private void resetPoseStack(Matrix3x2fStack poseStack) {
      if (this.crosshairOffset != null) {
         poseStack.popMatrix();
      }
   }

   private void renderObstructionCrosshair(GuiGraphicsExtractor guiGraphics) {
      this.renderCustomCrosshair(guiGraphics, OBSTRUCTED_CROSSHAIR_SPRITE, RenderPipelines.CROSSHAIR);
      this.renderCustomCrosshair(guiGraphics, OBSTRUCTED_CROSSHAIR_CROSS_SPRITE, RenderPipelines.GUI_TEXTURED);
   }

   private void renderObstructionIndicator(GuiGraphicsExtractor guiGraphics) {
      this.renderCustomCrosshair(guiGraphics, OBSTRUCTION_INDICATOR_SPRITE, RenderPipelines.CROSSHAIR);
   }

   private void renderCustomCrosshair(GuiGraphicsExtractor guiGraphics, Identifier sprite, RenderPipeline renderPipeline) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.gameMode.getPlayerMode() != GameType.SPECTATOR
         || ((HudAccessor)minecraft.gui.hud).invokeCanRenderCrosshairForSpectator(minecraft.hitResult)) {
         guiGraphics.blitSprite(renderPipeline, sprite, (guiGraphics.guiWidth() - 15) / 2, (guiGraphics.guiHeight() - 15) / 2, 15, 15);
      }
   }

   private static Vec2f computeCrosshairOffset(
      ITpcam instance, Camera camera, Matrix4fc modelViewMatrix, Matrix4f projectionMatrix, boolean isCrosshairDynamic, float partialTick
   ) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (instance.isTpcam() && player != null) {
         ObjectPickerConfig objectPickerConfig = Config.CLIENT.getObjectPickerConfig();
         double interactionRangeOverride = objectPickerConfig.isCustomRaytraceDistanceEnabled() ? objectPickerConfig.getCustomRaytraceDistance() : 0.0;
         PickContext.Builder pickContextBuilder = new PickContext.Builder(camera);
         if (isCrosshairDynamic) {
            pickContextBuilder.dynamicTrace();
         }

         PickContext pickContext = pickContextBuilder.build();
         HitResult hitResult = instance.getObjectPicker().pick(pickContext, interactionRangeOverride, partialTick, player);
         Vec3 position = hitResult.getLocation();
         if (!isCrosshairDynamic) {
            pickContext = pickContextBuilder.obstructionTrace(position).build();
            hitResult = instance.getObjectPicker().pick(pickContext, interactionRangeOverride, partialTick, player);
            position = hitResult.getLocation();
         }

         Vec2f projected = project2D(position.subtract(camera.position()), modelViewMatrix, projectionMatrix);
         Vec2f crosshairOffset = null;
         if (projected != null) {
            Window window = Minecraft.getInstance().getWindow();
            Vec2f screenSize = new Vec2f(window.getScreenWidth(), window.getScreenHeight());
            Vec2f center = screenSize.divide(2.0F);
            CrosshairConfig crosshairConfig = Config.CLIENT.getCrosshairConfig();
            double maxDistanceToObstruction = crosshairConfig.getObstructionIndicatorMaxDistanceToObstruction();
            if (isCrosshairDynamic
               || !crosshairConfig.isObstructionIndicatorEnabled()
               || maxDistanceToObstruction <= 0.0
               || position.distanceToSqr(player.getEyePosition()) <= maxDistanceToObstruction * maxDistanceToObstruction) {
               crosshairOffset = projected.subtract(center).divide(window.getGuiScale());
            }
         }

         return crosshairOffset;
      } else {
         return null;
      }
   }

   public void resetState() {
      this.init();
   }

   private static boolean computeIsCrosshairDynamic(ITpcam instance, @Nullable Entity cameraEntity) {
      if (!instance.isTpcam()) {
         return false;
      }

      return switch (Config.CLIENT.getCrosshairConfig().getCrosshairType()) {
         case ADAPTIVE -> instance.isAiming();
         case DYNAMIC -> {
            if (cameraEntity instanceof Player player && !player.isScoping()) {
               yield true;
            }

            yield false;
         }
         default -> false;
      };
   }

   private static boolean computeIsCrosshairVisible(ITpcam instance, @Nullable Vec2f crosshairOffset, boolean isCrosshairDynamic) {
      if (crosshairOffset == null && isCrosshairDynamic) {
         return false;
      }

      HitResult hitResult = Minecraft.getInstance().hitResult;

      return switch (Config.CLIENT.getCrosshairConfig().getCrosshairVisibility(Perspective.current())) {
         case NEVER -> false;
         case WHEN_AIMING -> instance.isAiming();
         case WHEN_IN_RANGE -> hitResult != null && hitResult.getType() != Type.MISS;
         case WHEN_AIMING_OR_IN_RANGE -> instance.isAiming() || hitResult != null && hitResult.getType() != Type.MISS;
         default -> true;
      };
   }

   private static boolean computeIsObstructionIndicatorVisible(ITpcam instance, @Nullable Vec2f crosshairOffset, boolean isCrosshairDynamic) {
      if (!instance.isTpcam()) {
         return false;
      }

      if (crosshairOffset == null || !Config.CLIENT.getCrosshairConfig().isObstructionIndicatorEnabled()) {
         return false;
      }

      if (isCrosshairDynamic) {
         return false;
      }

      if (!instance.isAiming() && Config.CLIENT.getCrosshairConfig().isObstructionIndicatorOnlyShownWhenAiming()) {
         return false;
      }

      int minDistanceToCrosshair = Config.CLIENT.getCrosshairConfig().getObstructionIndicatorMinDistanceToCrosshair();
      return crosshairOffset.lengthSquared() >= minDistanceToCrosshair * minDistanceToCrosshair;
   }

   private static boolean computeIsObstructionCrosshairVisible(ITpcam instance, boolean isObstructionIndicatorVisible) {
      if (!instance.isTpcam()) {
         return false;
      } else {
         return Minecraft.getInstance().debugEntries.isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)
            ? false
            : instance.isAiming() && isObstructionIndicatorVisible;
      }
   }

   @Override
   public boolean isCrosshairDynamic() {
      return this.isCrosshairDynamic;
   }

   @Override
   public boolean isCrosshairVisible() {
      return this.isCrosshairVisible;
   }

   @Override
   public boolean isObstructionCrosshairVisible() {
      return this.isObstructionCrosshairVisible;
   }

   @Override
   public boolean isObstructionIndicatorVisible() {
      return this.isObstructionIndicatorVisible;
   }

   @Nullable
   private static Vec2f project2D(Vec3 position, Matrix4fc modelView, Matrix4f projection) {
      Window window = Minecraft.getInstance().getWindow();
      int screenWidth = window.getScreenWidth();
      int screenHeight = window.getScreenHeight();
      if (screenWidth != 0 && screenHeight != 0) {
         Vector4f vec = new Vector4f((float)position.x(), (float)position.y(), (float)position.z(), 1.0F);
         vec.mul(modelView);
         vec.mul(projection);
         if (vec.w() == 0.0F) {
            return null;
         }

         float w = 1.0F / vec.w() * 0.5F;
         float x = (vec.x() * w + 0.5F) * screenWidth;
         float y = (vec.y() * w + 0.5F) * screenHeight;
         float z = vec.z() * w + 0.5F;
         vec.set(x, y, z, w);
         return !Float.isInfinite(x) && !Float.isInfinite(y) && !Float.isNaN(x) && !Float.isNaN(y) && !(w < 0.0F) ? new Vec2f(x, y) : null;
      } else {
         return null;
      }
   }
}
