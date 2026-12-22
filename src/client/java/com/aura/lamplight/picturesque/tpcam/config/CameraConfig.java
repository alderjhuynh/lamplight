package com.aura.lamplight.picturesque.tpcam.config;

import com.aura.lamplight.picturesque.tpcam.api.client.CameraDistanceAttributeMode;
import com.aura.lamplight.picturesque.tpcam.api.client.ViewBobbingMode;
import com.aura.lamplight.picturesque.tpcam.api.config.ICameraConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.BooleanValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.Builder;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.ConfigValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.DoubleValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.IntValue;

public class CameraConfig implements ICameraConfig {
   private final DoubleValue offsetX;
   private final DoubleValue offsetY;
   private final DoubleValue offsetZ;
   private final ConfigValue<List<? extends String>> offsetXPresets;
   private final ConfigValue<List<? extends String>> offsetYPresets;
   private final ConfigValue<List<? extends String>> offsetZPresets;
   private final DoubleValue minOffsetX;
   private final DoubleValue minOffsetY;
   private final DoubleValue minOffsetZ;
   private final DoubleValue maxOffsetX;
   private final DoubleValue maxOffsetY;
   private final DoubleValue maxOffsetZ;
   private final BooleanValue isOffsetXUnlimited;
   private final BooleanValue isOffsetYUnlimited;
   private final BooleanValue isOffsetZUnlimited;
   private final DoubleValue passengerOffsetXMultiplier;
   private final DoubleValue passengerOffsetYMultiplier;
   private final DoubleValue passengerOffsetZMultiplier;
   private final DoubleValue sprintOffsetXMultiplier;
   private final DoubleValue sprintOffsetYMultiplier;
   private final DoubleValue sprintOffsetZMultiplier;
   private final DoubleValue aimingOffsetXMultiplier;
   private final DoubleValue aimingOffsetYMultiplier;
   private final DoubleValue aimingOffsetZMultiplier;
   private final DoubleValue fallFlyingOffsetXMultiplier;
   private final DoubleValue fallFlyingOffsetYMultiplier;
   private final DoubleValue fallFlyingOffsetZMultiplier;
   private final DoubleValue climbingOffsetXMultiplier;
   private final DoubleValue climbingOffsetYMultiplier;
   private final DoubleValue climbingOffsetZMultiplier;
   private final DoubleValue passengerOffsetXModifier;
   private final DoubleValue passengerOffsetYModifier;
   private final DoubleValue passengerOffsetZModifier;
   private final DoubleValue sprintOffsetXModifier;
   private final DoubleValue sprintOffsetYModifier;
   private final DoubleValue sprintOffsetZModifier;
   private final DoubleValue aimingOffsetXModifier;
   private final DoubleValue aimingOffsetYModifier;
   private final DoubleValue aimingOffsetZModifier;
   private final DoubleValue fallFlyingOffsetXModifier;
   private final DoubleValue fallFlyingOffsetYModifier;
   private final DoubleValue fallFlyingOffsetZModifier;
   private final DoubleValue climbingOffsetXModifier;
   private final DoubleValue climbingOffsetYModifier;
   private final DoubleValue climbingOffsetZModifier;
   private final ConfigValue<CameraDistanceAttributeMode> cameraDistanceAttributeMode;
   private final DoubleValue keepCameraOutOfHeadMultiplier;
   private final DoubleValue offsetStepSize;
   private final DoubleValue cameraTransitionSpeedMultiplier;
   private final DoubleValue centerCameraWhenLookingDownAngle;
   private final BooleanValue isOffsetDynamic;
   private final BooleanValue isIgnoringBlockPillars;
   private final BooleanValue isCameraDecoupled;
   private final BooleanValue isCameraOrientedOnTeleport;
   private final BooleanValue isFovOverrideEnabled;
   private final DoubleValue fovOverride;
   private final ConfigValue<ViewBobbingMode> viewBobbingMode;
   private final BooleanValue isCameraTurningWithPlayer;
   private final IntValue cameraTurningWithPlayerDelay;
   private final ConfigValue<List<? extends String>> nonCollidableBlocks;
   private final DoubleValue cameraDragXMultiplier;
   private final DoubleValue cameraDragYMultiplier;
   private final DoubleValue cameraDragZMultiplier;
   private final DoubleValue cameraSwayXMaxAngle;
   private final DoubleValue cameraSwayZMaxAngle;
   private final DoubleValue cameraSwayXMaxVelocity;
   private final DoubleValue cameraSwayZMaxVelocity;

   protected CameraConfig(Builder builder) {
      builder.push("camera");
      builder.push("offset");
      this.offsetX = builder.comment("Third person camera x-offset.")
         .translation("lamplight.tpcam.configuration.camera.offset.offset_x")
         .defineInRange("offset_x", -0.75, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.offsetY = builder.comment("Third person camera y-offset.")
         .translation("lamplight.tpcam.configuration.camera.offset.offset_y")
         .defineInRange("offset_y", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.offsetZ = builder.comment("Third person camera z-offset.")
         .translation("lamplight.tpcam.configuration.camera.offset.offset_z")
         .defineInRange("offset_z", 4.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.push("presets");
      this.offsetXPresets = builder.comment(
            "A list of x-offset presets that can be toggled via the 'Toggle X-Offset Presets' keybind. WARNING: Duplicate entries can result in undefined behavior!"
         )
         .translation("lamplight.tpcam.configuration.camera.offset.presets.offset_x_presets")
         .defineList("presets_offset_x", ArrayList::new, String::new, Config.ClientConfig::isValidDouble);
      this.offsetYPresets = builder.comment(
            "A list of y-offset presets that can be toggled via the 'Toggle Y-Offset Presets' keybind. WARNING: Duplicate entries can result in undefined behavior!"
         )
         .translation("lamplight.tpcam.configuration.camera.offset.presets.offset_y_presets")
         .defineList("presets_offset_y", ArrayList::new, String::new, Config.ClientConfig::isValidDouble);
      this.offsetZPresets = builder.comment(
            "A list of z-offset presets that can be toggled via the 'Toggle Z-Offset Presets' keybind. WARNING: Duplicate entries can result in undefined behavior!"
         )
         .translation("lamplight.tpcam.configuration.camera.offset.presets.offset_z_presets")
         .defineList("presets_offset_z", ArrayList::new, String::new, Config.ClientConfig::isValidDouble);
      builder.pop();
      builder.push("min");
      this.minOffsetX = builder.comment("When x-offset is limited this is the minimum amount.")
         .translation("lamplight.tpcam.configuration.camera.offset.min.min_offset_x")
         .defineInRange("min_offset_x", -3.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.minOffsetY = builder.comment("When y-offset is limited this is the minimum amount.")
         .translation("lamplight.tpcam.configuration.camera.offset.min.min_offset_y")
         .defineInRange("min_offset_y", -1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.minOffsetZ = builder.comment("When z-offset is limited this is the minimum amount.")
         .translation("lamplight.tpcam.configuration.camera.offset.min.min_offset_z")
         .defineInRange("min_offset_z", -3.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("max");
      this.maxOffsetX = builder.comment("When x-offset is limited this is the maximum amount.")
         .translation("lamplight.tpcam.configuration.camera.offset.max.max_offset_x")
         .defineInRange("max_offset_x", 3.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.maxOffsetY = builder.comment("When y-offset is limited this is the maximum amount.")
         .translation("lamplight.tpcam.configuration.camera.offset.max.max_offset_y")
         .defineInRange("max_offset_y", 1.5, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.maxOffsetZ = builder.comment("When z-offset is limited this is the maximum amount.")
         .translation("lamplight.tpcam.configuration.camera.offset.max.max_offset_z")
         .defineInRange("max_offset_z", 5.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("limits");
      this.isOffsetXUnlimited = builder.comment("Whether x-offset adjustment has limits.")
         .translation("lamplight.tpcam.configuration.camera.offset.limits.unlimited_offset_x")
         .define("unlimited_offset_x", false);
      this.isOffsetYUnlimited = builder.comment("Whether y-offset adjustment has limits.")
         .translation("lamplight.tpcam.configuration.camera.offset.limits.unlimited_offset_y")
         .define("unlimited_offset_y", false);
      this.isOffsetZUnlimited = builder.comment("Whether z-offset adjustment has limits.")
         .translation("lamplight.tpcam.configuration.camera.offset.limits.unlimited_offset_z")
         .define("unlimited_offset_z", false);
      builder.pop();
      builder.push("multiplier");
      builder.push("passenger");
      this.passengerOffsetXMultiplier = builder.comment("x-offset multiplier for when the player is a passenger.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.passenger.multiplier_offset_x")
         .defineInRange("multiplier_offset_x", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.passengerOffsetYMultiplier = builder.comment("y-offset multiplier for when the player is a passenger.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.passenger.multiplier_offset_y")
         .defineInRange("multiplier_offset_y", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.passengerOffsetZMultiplier = builder.comment("z-offset multiplier for when the player is a passenger.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.passenger.multiplier_offset_z")
         .defineInRange("multiplier_offset_z", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("sprint");
      this.sprintOffsetXMultiplier = builder.comment("x-offset multiplier for when the player is sprinting.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.sprint.multiplier_offset_x")
         .defineInRange("multiplier_offset_x", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.sprintOffsetYMultiplier = builder.comment("y-offset multiplier for when the player is sprinting.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.sprint.multiplier_offset_y")
         .defineInRange("multiplier_offset_y", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.sprintOffsetZMultiplier = builder.comment("z-offset multiplier for when the player is sprinting.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.sprint.multiplier_offset_z")
         .defineInRange("multiplier_offset_z", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("aiming");
      this.aimingOffsetXMultiplier = builder.comment("x-offset multiplier for when the player is aiming.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.aiming.multiplier_offset_x")
         .defineInRange("multiplier_offset_x", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.aimingOffsetYMultiplier = builder.comment("y-offset multiplier for when the player is aiming.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.aiming.multiplier_offset_y")
         .defineInRange("multiplier_offset_y", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.aimingOffsetZMultiplier = builder.comment("z-offset multiplier for when the player is aiming.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.aiming.multiplier_offset_z")
         .defineInRange("multiplier_offset_z", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("fall_flying");
      this.fallFlyingOffsetXMultiplier = builder.comment("x-offset multiplier for when using Elytra.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.fall_flying.multiplier_offset_x")
         .defineInRange("multiplier_offset_x", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.fallFlyingOffsetYMultiplier = builder.comment("y-offset multiplier for when using Elytra.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.fall_flying.multiplier_offset_y")
         .defineInRange("multiplier_offset_y", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.fallFlyingOffsetZMultiplier = builder.comment("z-offset multiplier for when using Elytra.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.fall_flying.multiplier_offset_z")
         .defineInRange("multiplier_offset_z", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("climbing");
      this.climbingOffsetXMultiplier = builder.comment("x-offset multiplier for when the player is climbing.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.climbing.multiplier_offset_x")
         .defineInRange("multiplier_offset_x", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.climbingOffsetYMultiplier = builder.comment("y-offset multiplier for when the player is climbing.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.climbing.multiplier_offset_y")
         .defineInRange("multiplier_offset_y", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.climbingOffsetZMultiplier = builder.comment("z-offset multiplier for when the player is climbing.")
         .translation("lamplight.tpcam.configuration.camera.offset.multiplier.climbing.multiplier_offset_z")
         .defineInRange("multiplier_offset_z", 1.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.pop();
      builder.push("modifiers");
      builder.push("passenger");
      this.passengerOffsetXModifier = builder.comment("x-offset modifier for when the player is a passenger.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.passenger.modifier_offset_x")
         .defineInRange("modifier_offset_x", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.passengerOffsetYModifier = builder.comment("y-offset modifier for when the player is a passenger.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.passenger.modifier_offset_y")
         .defineInRange("modifier_offset_y", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.passengerOffsetZModifier = builder.comment("z-offset modifier for when the player is a passenger.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.passenger.modifier_offset_z")
         .defineInRange("modifier_offset_z", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("sprint");
      this.sprintOffsetXModifier = builder.comment("x-offset modifier for when the player is sprinting.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.sprint.modifier_offset_x")
         .defineInRange("modifier_offset_x", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.sprintOffsetYModifier = builder.comment("y-offset modifier for when the player is sprinting.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.sprint.modifier_offset_y")
         .defineInRange("modifier_offset_y", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.sprintOffsetZModifier = builder.comment("z-offset modifier for when the player is sprinting.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.sprint.modifier_offset_z")
         .defineInRange("modifier_offset_z", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("aiming");
      this.aimingOffsetXModifier = builder.comment("x-offset modifier for when the player is aiming.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.aiming.modifier_offset_x")
         .defineInRange("modifier_offset_x", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.aimingOffsetYModifier = builder.comment("y-offset modifier for when the player is aiming.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.aiming.modifier_offset_y")
         .defineInRange("modifier_offset_y", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.aimingOffsetZModifier = builder.comment("z-offset modifier for when the player is aiming.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.aiming.modifier_offset_z")
         .defineInRange("modifier_offset_z", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("fall_flying");
      this.fallFlyingOffsetXModifier = builder.comment("x-offset modifier for when using Elytra.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.fall_flying.modifier_offset_x")
         .defineInRange("modifier_offset_x", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.fallFlyingOffsetYModifier = builder.comment("y-offset modifier for when using Elytra.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.fall_flying.modifier_offset_y")
         .defineInRange("modifier_offset_y", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.fallFlyingOffsetZModifier = builder.comment("z-offset modifier for when using Elytra.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.fall_flying.modifier_offset_z")
         .defineInRange("modifier_offset_z", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.push("climbing");
      this.climbingOffsetXModifier = builder.comment("x-offset modifier for when the player is climbing.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.climbing.modifier_offset_x")
         .defineInRange("modifier_offset_x", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.climbingOffsetYModifier = builder.comment("y-offset modifier for when the player is climbing.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.climbing.modifier_offset_y")
         .defineInRange("modifier_offset_y", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.climbingOffsetZModifier = builder.comment("z-offset modifier for when the player is climbing.")
         .translation("lamplight.tpcam.configuration.camera.offset.modifier.climbing.modifier_offset_z")
         .defineInRange("modifier_offset_z", 0.0, -Double.MAX_VALUE, Double.MAX_VALUE);
      builder.pop();
      builder.pop();
      this.isOffsetDynamic = builder.comment("Whether to dynamically adjust camera offsets depending on space constraints.")
         .translation("lamplight.tpcam.configuration.camera.offset.dynamic_offsets")
         .define("dynamic_offsets", true);
      this.offsetStepSize = builder.comment("Size of the offset adjustment per step.")
         .translation("lamplight.tpcam.configuration.camera.offset.step_size")
         .defineInRange("step_size", 0.025, -Double.MAX_VALUE, Double.MAX_VALUE);
      this.isIgnoringBlockPillars = builder.comment(
            "Whether to ignore block pillars, such as tree trunks, when calculating camera offsets. This improves overall immersion at the cost of block targeting accessibility."
         )
         .translation("lamplight.tpcam.configuration.camera.offset.ignore_block_pillars")
         .define("ignore_block_pillars", false);
      builder.pop();
      this.keepCameraOutOfHeadMultiplier = builder.comment(
            "The distance multiplier on whether to hide the player model if the camera gets too close to it. Set to 0 to disable."
         )
         .translation("lamplight.tpcam.configuration.camera.keep_camera_out_of_head_distance_multiplier")
         .defineInRange("keep_camera_out_of_head_distance_multiplier", 0.75, 0.0, Double.MAX_VALUE);
      this.cameraTransitionSpeedMultiplier = builder.comment("The speed multiplier at which the camera transitions between positions.")
         .translation("lamplight.tpcam.configuration.camera.camera_transition_speed_multiplier")
         .defineInRange("camera_transition_speed_multiplier", 0.25, 0.05, 1.0);
      this.centerCameraWhenLookingDownAngle = builder.comment("The angle at which the camera will be centered when looking down. Set to 0 to disable.")
         .translation("lamplight.tpcam.configuration.camera.center_camera_when_looking_down_angle")
         .defineInRange("center_camera_when_looking_down_angle", 1.0, 0.0, 90.0);
      this.cameraDistanceAttributeMode = builder.comment("Defines how to handle the camera distance attribute.")
         .translation("lamplight.tpcam.configuration.camera.camera_distance_attribute_mode")
         .defineEnum("camera_distance_attribute_mode", CameraDistanceAttributeMode.RELATIVE, CameraDistanceAttributeMode.values());
      this.isCameraDecoupled = builder.comment("Whether to decouple the camera rotation from the player rotation.")
         .translation("lamplight.tpcam.configuration.camera.decoupled_camera")
         .define("decoupled_camera", true);
      this.isCameraOrientedOnTeleport = builder.comment(
            "Whether to orient the camera rotation when the player is teleported. This includes passenger (dis-)mounting and traveling through portals."
         )
         .translation("lamplight.tpcam.configuration.camera.orient_camera_on_teleport")
         .define("orient_camera_on_teleport", true);
      builder.push("fov");
      this.isFovOverrideEnabled = builder.comment("Whether to apply the FOV override when in shoulder surfing perspective.")
         .translation("lamplight.tpcam.configuration.camera.fov.fov_override_enabled")
         .define("fov_override_enabled", false);
      this.fovOverride = builder.comment("The camera FOV when in shoulder surfing perspective. Depends on config option 'fov_override_enabled'.")
         .translation("lamplight.tpcam.configuration.camera.fov.fov_override")
         .defineInRange("fov_override", 70.0, 30.0, 110.0);
      builder.pop();
      this.viewBobbingMode = builder.comment("Whether to apply view bobbing in shoulder surfing perspective. Set to INHERIT to inherit vanilla setting.")
         .translation("lamplight.tpcam.configuration.camera.view_bobbing_mode")
         .defineEnum("view_bobbing_mode", ViewBobbingMode.INHERIT, ViewBobbingMode.values());
      this.isCameraTurningWithPlayer = builder.comment("Whether to turn the camera with the player when camera is decoupled.")
         .translation("lamplight.tpcam.configuration.camera.turn_with_player")
         .define("turn_with_player", false);
      this.cameraTurningWithPlayerDelay = builder.comment("The delay in ticks after which the camera will turn with the player.")
         .translation("lamplight.tpcam.configuration.camera.turn_with_player_delay")
         .defineInRange("turn_with_player_delay", 40, 1, Integer.MAX_VALUE);
      this.nonCollidableBlocks = builder.comment(
            "The list of blocks that do not collide with the camera. Must be transparent blocks or blocks that do not take up a full block. This config option supports regular expressions. Example: 'minecraft:.*leaves' matches 'minecraft:oak_leaves' and 'minecraft:spruce_leaves'."
         )
         .translation("lamplight.tpcam.configuration.camera.non_collidable_blocks")
         .defineList("non_collidable_blocks", ArrayList::new, String::new, Objects::nonNull);
      builder.push("camera_drag");
      this.cameraDragXMultiplier = builder.comment("x-axis multiplier for camera drag.")
         .translation("lamplight.tpcam.configuration.camera.camera_drag.multiplier_axis_x")
         .defineInRange("multiplier_axis_x", 0.0, 0.0, 5.0);
      this.cameraDragYMultiplier = builder.comment("y-axis multiplier for camera drag.")
         .translation("lamplight.tpcam.configuration.camera.camera_drag.multiplier_axis_y")
         .defineInRange("multiplier_axis_y", 0.0, 0.0, 5.0);
      this.cameraDragZMultiplier = builder.comment("z-axis multiplier for camera drag.")
         .translation("lamplight.tpcam.configuration.camera.camera_drag.multiplier_axis_z")
         .defineInRange("multiplier_axis_z", 0.0, 0.0, 5.0);
      builder.pop();
      builder.push("camera_sway");
      this.cameraSwayXMaxAngle = builder.comment("The maximum x-axis angle in degrees. Set to 0 to disable.")
         .translation("lamplight.tpcam.configuration.camera.camera_sway.max_angle_axis_x")
         .defineInRange("max_angle_axis_x", 0.0, -30.0, 30.0);
      this.cameraSwayZMaxAngle = builder.comment("The maximum x-axis angle in degrees. Set to 0 to disable.")
         .translation("lamplight.tpcam.configuration.camera.camera_sway.max_angle_axis_z")
         .defineInRange("max_angle_axis_z", 0.0, -30.0, 30.0);
      this.cameraSwayXMaxVelocity = builder.comment("The velocity of the player in blocks per second, where the maximum camera x-axis sway is applied.")
         .translation("lamplight.tpcam.configuration.camera.camera_sway.max_velocity_axis_x")
         .defineInRange("max_velocity_axis_x", 5.0, 0.05, 1000.0);
      this.cameraSwayZMaxVelocity = builder.comment("The velocity of the player in blocks per second, where the maximum camera z-axis sway is applied.")
         .translation("lamplight.tpcam.configuration.camera.camera_sway.max_velocity_axis_z")
         .defineInRange("max_velocity_axis_z", 5.0, 0.05, 1000.0);
      builder.pop();
      builder.pop();
   }

   @Override
   public double getOffsetX() {
      return (Double)this.offsetX.get();
   }

   @Override
   public double getOffsetY() {
      return (Double)this.offsetY.get();
   }

   @Override
   public double getOffsetZ() {
      return (Double)this.offsetZ.get();
   }

   @Override
   public List<Double> getOffsetXPresets() {
      return this.offsetXPresets.get().stream().map(Double::parseDouble).toList();
   }

   @Override
   public List<Double> getOffsetYPresets() {
      return this.offsetYPresets.get().stream().map(Double::parseDouble).toList();
   }

   @Override
   public List<Double> getOffsetZPresets() {
      return this.offsetZPresets.get().stream().map(Double::parseDouble).toList();
   }

   @Override
   public double getMinOffsetX() {
      return (Double)this.minOffsetX.get();
   }

   @Override
   public double getMinOffsetY() {
      return (Double)this.minOffsetY.get();
   }

   @Override
   public double getMinOffsetZ() {
      return (Double)this.minOffsetZ.get();
   }

   @Override
   public double getMaxOffsetX() {
      return (Double)this.maxOffsetX.get();
   }

   @Override
   public double getMaxOffsetY() {
      return (Double)this.maxOffsetY.get();
   }

   @Override
   public double getMaxOffsetZ() {
      return (Double)this.maxOffsetZ.get();
   }

   @Override
   public boolean isOffsetXUnlimited() {
      return (Boolean)this.isOffsetXUnlimited.get();
   }

   @Override
   public boolean isOffsetYUnlimited() {
      return (Boolean)this.isOffsetYUnlimited.get();
   }

   @Override
   public boolean isOffsetZUnlimited() {
      return (Boolean)this.isOffsetZUnlimited.get();
   }

   @Override
   public double getPassengerOffsetXMultiplier() {
      return (Double)this.passengerOffsetXMultiplier.get();
   }

   @Override
   public double getPassengerOffsetYMultiplier() {
      return (Double)this.passengerOffsetYMultiplier.get();
   }

   @Override
   public double getPassengerOffsetZMultiplier() {
      return (Double)this.passengerOffsetZMultiplier.get();
   }

   @Override
   public double getSprintOffsetXMultiplier() {
      return (Double)this.sprintOffsetXMultiplier.get();
   }

   @Override
   public double getSprintOffsetYMultiplier() {
      return (Double)this.sprintOffsetYMultiplier.get();
   }

   @Override
   public double getSprintOffsetZMultiplier() {
      return (Double)this.sprintOffsetZMultiplier.get();
   }

   @Override
   public double getAimingOffsetXMultiplier() {
      return (Double)this.aimingOffsetXMultiplier.get();
   }

   @Override
   public double getAimingOffsetYMultiplier() {
      return (Double)this.aimingOffsetYMultiplier.get();
   }

   @Override
   public double getAimingOffsetZMultiplier() {
      return (Double)this.aimingOffsetZMultiplier.get();
   }

   @Override
   public double getFallFlyingOffsetXMultiplier() {
      return (Double)this.fallFlyingOffsetXMultiplier.get();
   }

   @Override
   public double getFallFlyingOffsetYMultiplier() {
      return (Double)this.fallFlyingOffsetYMultiplier.get();
   }

   @Override
   public double getFallFlyingOffsetZMultiplier() {
      return (Double)this.fallFlyingOffsetZMultiplier.get();
   }

   @Override
   public double getClimbingOffsetXMultiplier() {
      return (Double)this.climbingOffsetXMultiplier.get();
   }

   @Override
   public double getClimbingOffsetYMultiplier() {
      return (Double)this.climbingOffsetYMultiplier.get();
   }

   @Override
   public double getClimbingOffsetZMultiplier() {
      return (Double)this.climbingOffsetZMultiplier.get();
   }

   @Override
   public double getPassengerOffsetXModifier() {
      return (Double)this.passengerOffsetXModifier.get();
   }

   @Override
   public double getPassengerOffsetYModifier() {
      return (Double)this.passengerOffsetYModifier.get();
   }

   @Override
   public double getPassengerOffsetZModifier() {
      return (Double)this.passengerOffsetZModifier.get();
   }

   @Override
   public double getSprintOffsetXModifier() {
      return (Double)this.sprintOffsetXModifier.get();
   }

   @Override
   public double getSprintOffsetYModifier() {
      return (Double)this.sprintOffsetYModifier.get();
   }

   @Override
   public double getSprintOffsetZModifier() {
      return (Double)this.sprintOffsetZModifier.get();
   }

   @Override
   public double getAimingOffsetXModifier() {
      return (Double)this.aimingOffsetXModifier.get();
   }

   @Override
   public double getAimingOffsetYModifier() {
      return (Double)this.aimingOffsetYModifier.get();
   }

   @Override
   public double getAimingOffsetZModifier() {
      return (Double)this.aimingOffsetZModifier.get();
   }

   @Override
   public double getFallFlyingOffsetXModifier() {
      return (Double)this.fallFlyingOffsetXModifier.get();
   }

   @Override
   public double getFallFlyingOffsetYModifier() {
      return (Double)this.fallFlyingOffsetYModifier.get();
   }

   @Override
   public double getFallFlyingOffsetZModifier() {
      return (Double)this.fallFlyingOffsetZModifier.get();
   }

   @Override
   public double getClimbingOffsetXModifier() {
      return (Double)this.climbingOffsetXModifier.get();
   }

   @Override
   public double getClimbingOffsetYModifier() {
      return (Double)this.climbingOffsetYModifier.get();
   }

   @Override
   public double getClimbingOffsetZModifier() {
      return (Double)this.climbingOffsetZModifier.get();
   }

   @Override
   public CameraDistanceAttributeMode getCameraDistanceAttributeMode() {
      return (CameraDistanceAttributeMode)this.cameraDistanceAttributeMode.get();
   }

   @Override
   public double keepCameraOutOfHeadMultiplier() {
      return (Double)this.keepCameraOutOfHeadMultiplier.get();
   }

   @Override
   public double getCameraStepSize() {
      return (Double)this.offsetStepSize.get();
   }

   @Override
   public double getCameraTransitionSpeedMultiplier() {
      return (Double)this.cameraTransitionSpeedMultiplier.get();
   }

   @Override
   public double getCenterCameraWhenLookingDownAngle() {
      return (Double)this.centerCameraWhenLookingDownAngle.get();
   }

   @Override
   public boolean isOffsetDynamic() {
      return (Boolean)this.isOffsetDynamic.get();
   }

   @Override
   public boolean isIgnoringBlockPillars() {
      return (Boolean)this.isIgnoringBlockPillars.get();
   }

   @Override
   public boolean isCameraDecoupled() {
      return (Boolean)this.isCameraDecoupled.get();
   }

   @Override
   public boolean isCameraOrientedOnTeleport() {
      return (Boolean)this.isCameraOrientedOnTeleport.get();
   }

   @Override
   public boolean isFovOverrideEnabled() {
      return (Boolean)this.isFovOverrideEnabled.get();
   }

   @Override
   public float getFovOverride() {
      return ((Double)this.fovOverride.get()).floatValue();
   }

   @Override
   public ViewBobbingMode getViewBobbingMode() {
      return (ViewBobbingMode)this.viewBobbingMode.get();
   }

   @Override
   public boolean isCameraTurningWithPlayer() {
      return (Boolean)this.isCameraTurningWithPlayer.get();
   }

   @Override
   public int getCameraTurningWithPlayerDelay() {
      return (Integer)this.cameraTurningWithPlayerDelay.get();
   }

   @Override
   public List<? extends String> getNonCollidableBlocks() {
      return (List<? extends String>)this.nonCollidableBlocks.get();
   }

   @Override
   public double getCameraDragXMultiplier() {
      return (Double)this.cameraDragXMultiplier.get();
   }

   @Override
   public double getCameraDragYMultiplier() {
      return (Double)this.cameraDragYMultiplier.get();
   }

   @Override
   public double getCameraDragZMultiplier() {
      return (Double)this.cameraDragZMultiplier.get();
   }

   @Override
   public double getCameraSwayXMaxAngle() {
      return (Double)this.cameraSwayXMaxAngle.get();
   }

   @Override
   public double getCameraSwayZMaxAngle() {
      return (Double)this.cameraSwayZMaxAngle.get();
   }

   @Override
   public double getCameraSwayXMaxVelocity() {
      return (Double)this.cameraSwayXMaxVelocity.get();
   }

   @Override
   public double getCameraSwayZMaxVelocity() {
      return (Double)this.cameraSwayZMaxVelocity.get();
   }

   public void adjustCameraLeft() {
      Config.CLIENT.set(this.offsetX, this.addStep(this.getOffsetX(), this.getMaxOffsetX(), this.isOffsetXUnlimited()));
   }

   public void adjustCameraRight() {
      Config.CLIENT.set(this.offsetX, this.subStep(this.getOffsetX(), this.getMinOffsetX(), this.isOffsetXUnlimited()));
   }

   public void adjustCameraUp() {
      Config.CLIENT.set(this.offsetY, this.addStep(this.getOffsetY(), this.getMaxOffsetY(), this.isOffsetYUnlimited()));
   }

   public void adjustCameraDown() {
      Config.CLIENT.set(this.offsetY, this.subStep(this.getOffsetY(), this.getMinOffsetY(), this.isOffsetYUnlimited()));
   }

   public void adjustCameraIn() {
      Config.CLIENT.set(this.offsetZ, this.subStep(this.getOffsetZ(), this.getMinOffsetZ(), this.isOffsetZUnlimited()));
   }

   public void adjustCameraOut() {
      Config.CLIENT.set(this.offsetZ, this.addStep(this.getOffsetZ(), this.getMaxOffsetZ(), this.isOffsetZUnlimited()));
   }

   public void toggleOffsetXPreset() {
      this.toggleOffsetPreset(this.offsetX, this.getOffsetXPresets());
   }

   public void toggleOffsetYPreset() {
      this.toggleOffsetPreset(this.offsetY, this.getOffsetYPresets());
   }

   public void toggleOffsetZPreset() {
      this.toggleOffsetPreset(this.offsetZ, this.getOffsetZPresets());
   }

   private void toggleOffsetPreset(DoubleValue offset, List<Double> presets) {
      if (!presets.isEmpty()) {
         int closestIndex = 0;
         Double currentOffset = (Double)offset.get();
         double distance = Math.abs(currentOffset - presets.getFirst());

         for (int x = 1; x < presets.size(); x++) {
            Double preset = presets.get(x);
            double newDistance = Math.abs(currentOffset - preset);
            if (newDistance <= distance) {
               closestIndex = x;
               distance = newDistance;
            }
         }

         double newOffset;
         if (closestIndex == presets.size() - 1) {
            newOffset = presets.getFirst();
         } else {
            newOffset = presets.get(closestIndex + 1);
         }

         Config.CLIENT.set(offset, newOffset);
      }
   }

   private double addStep(double value, double max, boolean unlimited) {
      double next = value + this.getCameraStepSize();
      return unlimited ? next : Math.min(next, max);
   }

   private double subStep(double value, double min, boolean unlimited) {
      double next = value - this.getCameraStepSize();
      return unlimited ? next : Math.max(next, min);
   }

   public void swapShoulder() {
      Config.CLIENT.set(this.offsetX, -this.getOffsetX());
   }

   public void toggleCameraCoupling() {
      Config.CLIENT.set(this.isCameraDecoupled, !this.isCameraDecoupled());
   }
}
