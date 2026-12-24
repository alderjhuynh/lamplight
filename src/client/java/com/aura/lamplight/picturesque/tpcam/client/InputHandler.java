package com.aura.lamplight.picturesque.tpcam.client;

import com.aura.lamplight.challenge.LeftShoulderViewPayload;
import com.aura.lamplight.client.LamplightKeyCategories;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.math.Vec2f;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.client.mixin.picturesque.tpcam.ClientInputAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

public class InputHandler {
   public static final Category GENERAL = LamplightKeyCategories.TPCAM;
   public static final KeyMapping CAMERA_LEFT = createKeyMapping("adjust_camera_left", 263);
   public static final KeyMapping CAMERA_RIGHT = createKeyMapping("adjust_camera_right", 262);
   public static final KeyMapping CAMERA_IN = createKeyMapping("adjust_camera_in", 265);
   public static final KeyMapping CAMERA_OUT = createKeyMapping("adjust_camera_out", 264);
   public static final KeyMapping CAMERA_UP = createKeyMapping("adjust_camera_up", 266);
   public static final KeyMapping CAMERA_DOWN = createKeyMapping("adjust_camera_down", 267);
   public static final KeyMapping SWAP_SHOULDER = createKeyMapping("swap_shoulder", 85);
   public static final KeyMapping TOGGLE_FIRST_PERSON = createKeyMapping("toggle_first_person", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping TOGGLE_THIRD_PERSON_FRONT = createKeyMapping("toggle_third_person_front", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping TOGGLE_THIRD_PERSON_BACK = createKeyMapping("toggle_third_person_back", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping FREE_LOOK = createKeyMapping("free_look", 342);
   public static final KeyMapping TOGGLE_CAMERA_COUPLING = createKeyMapping("toggle_camera_coupling", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping TOGGLE_X_OFFSET_PRESETS = createKeyMapping("toggle_x_offset_presets", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping TOGGLE_Y_OFFSET_PRESETS = createKeyMapping("toggle_y_offset_presets", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping TOGGLE_Z_OFFSET_PRESETS = createKeyMapping("toggle_z_offset_presets", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping ENTER_FIRST_PERSON = createKeyMapping("enter_first_person", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping ENTER_THIRD_PERSON_FRONT = createKeyMapping("enter_third_person_front", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping ENTER_THIRD_PERSON_BACK = createKeyMapping("enter_third_person_back", InputConstants.UNKNOWN.getValue());
   public static final KeyMapping ENTER_SHOULDER_SURFING = createKeyMapping("enter_shoulder_surfing", InputConstants.UNKNOWN.getValue());
   private final Tpcam instance;

   public InputHandler(Tpcam instance) {
      this.instance = instance;
   }

   public void tick() {
      Options options = Minecraft.getInstance().options;
      Perspective before = Perspective.current();

      while (TOGGLE_FIRST_PERSON.consumeClick()) {
         if (this.instance.isTpcam()) {
            this.instance.changePerspective(Perspective.FIRST_PERSON);
         } else {
            this.instance.changePerspective(Perspective.SHOULDER_SURFING);
         }
      }

      while (TOGGLE_THIRD_PERSON_FRONT.consumeClick()) {
         if (this.instance.isTpcam()) {
            this.instance.changePerspective(Perspective.THIRD_PERSON_FRONT);
         } else {
            this.instance.changePerspective(Perspective.SHOULDER_SURFING);
         }
      }

      while (TOGGLE_THIRD_PERSON_BACK.consumeClick()) {
         if (this.instance.isTpcam()) {
            this.instance.changePerspective(Perspective.THIRD_PERSON_BACK);
         } else {
            this.instance.changePerspective(Perspective.SHOULDER_SURFING);
         }
      }

      while (ENTER_FIRST_PERSON.consumeClick()) {
         this.instance.changePerspective(Perspective.FIRST_PERSON);
      }

      while (ENTER_THIRD_PERSON_FRONT.consumeClick()) {
         this.instance.changePerspective(Perspective.THIRD_PERSON_FRONT);
      }

      while (ENTER_THIRD_PERSON_BACK.consumeClick()) {
         this.instance.changePerspective(Perspective.THIRD_PERSON_BACK);
      }

      while (ENTER_SHOULDER_SURFING.consumeClick()) {
         this.instance.changePerspective(Perspective.SHOULDER_SURFING);
      }

      while (CAMERA_LEFT.consumeClick()) {
         if (this.instance.isTpcam()) {
            Config.CLIENT.getCameraConfig().adjustCameraLeft();
         }
      }

      while (CAMERA_RIGHT.consumeClick()) {
         if (this.instance.isTpcam()) {
            Config.CLIENT.getCameraConfig().adjustCameraRight();
         }
      }

      while (CAMERA_OUT.consumeClick()) {
         if (this.instance.isTpcam()) {
            Config.CLIENT.getCameraConfig().adjustCameraOut();
         }
      }

      while (CAMERA_IN.consumeClick()) {
         if (this.instance.isTpcam()) {
            Config.CLIENT.getCameraConfig().adjustCameraIn();
         }
      }

      while (CAMERA_UP.consumeClick()) {
         if (this.instance.isTpcam()) {
            Config.CLIENT.getCameraConfig().adjustCameraUp();
         }
      }

      while (CAMERA_DOWN.consumeClick()) {
         if (this.instance.isTpcam()) {
            Config.CLIENT.getCameraConfig().adjustCameraDown();
         }
      }

      while (SWAP_SHOULDER.consumeClick()) {
         if (this.instance.isTpcam()) {
            this.instance.swapShoulder();
         }
      }

      while (options.keyTogglePerspective.consumeClick()) {
         this.instance.togglePerspective();
      }

      Perspective after = Perspective.current();
      if (after != before && after != Perspective.SHOULDER_SURFING
            && ClientPlayNetworking.canSend(LeftShoulderViewPayload.TYPE)) {
         ClientPlayNetworking.send(LeftShoulderViewPayload.INSTANCE);
      }

      while (FREE_LOOK.consumeClick()) {
      }

      while (TOGGLE_CAMERA_COUPLING.consumeClick()) {
         this.instance.toggleCameraCoupling();
      }

      while (TOGGLE_X_OFFSET_PRESETS.consumeClick()) {
         this.instance.toggleOffsetXPreset();
      }

      while (TOGGLE_Y_OFFSET_PRESETS.consumeClick()) {
         this.instance.toggleOffsetYPreset();
      }

      while (TOGGLE_Z_OFFSET_PRESETS.consumeClick()) {
         this.instance.toggleOffsetZPreset();
      }
   }

   public void updateMovementInput(ClientInput input) {
      Minecraft minecraft = Minecraft.getInstance();
      Entity cameraEntity = minecraft.getCameraEntity();
      if (!this.instance.isFreeLooking() && cameraEntity != null && !EventHooks.isForcingVanillaPlayerInput(cameraEntity)) {
         Vec2f moveVector = new Vec2f(input.getMoveVector());
         if (this.instance.isTpcam() && minecraft.player != null && cameraEntity == minecraft.player && moveVector.lengthSquared() > 0.0) {
            TpcamCamera camera = this.instance.getCamera();
            LocalPlayer player = minecraft.player;
            float yRot = player.getYRot();
            if (this.instance.isCameraDecoupled() && !this.instance.isLookFollowingCrosshairTarget()) {
               float cameraXRot = camera.getXRot();
               float cameraYRot = camera.getYRot();
               Vec2f rotated = moveVector.rotateDegrees(cameraYRot);
               float xRot = cameraXRot * 0.5F;
               float xRotO = player.getXRot();
               float yRotO = yRot;
               float var15 = (float)Mth.wrapDegrees(Math.atan2(-rotated.x(), rotated.y()) * 180.0F / (float)Math.PI);
               float turningSpeedMultiplier = (float)Config.CLIENT.getPlayerConfig().getTurningSpeedMultiplier();
               xRot = xRotO + Mth.degreesDifference(xRotO, xRot) * turningSpeedMultiplier;
               yRot = yRotO + Mth.degreesDifference(yRotO, var15) * turningSpeedMultiplier;
               player.setXRot(xRot);
               player.setYRot(yRot);
            }

            Vec2f rotated = moveVector.rotateDegrees(Mth.degreesDifference(yRot, camera.getYRot()));
            ((ClientInputAccessor)input).setMoveVector(rotated.toVec2());
         }
      }
   }

   @NotNull
   private static KeyMapping createKeyMapping(String key, int keyCode) {
      return new KeyMapping("key.lamplight.tpcam." + key, keyCode, GENERAL);
   }
}
