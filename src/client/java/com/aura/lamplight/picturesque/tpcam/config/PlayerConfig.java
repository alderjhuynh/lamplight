package com.aura.lamplight.picturesque.tpcam.config;

import com.aura.lamplight.picturesque.tpcam.api.client.TurningMode;
import com.aura.lamplight.picturesque.tpcam.api.config.IPlayerConfig;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.BooleanValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.Builder;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.ConfigValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.DoubleValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.IntValue;

public class PlayerConfig implements IPlayerConfig {
   private final DoubleValue hidePlayerWhenLookingUpAngle;
   private final BooleanValue playerTransparency;
   private final BooleanValue isPlayerTransparentWhenAiming;
   private final BooleanValue isPlayerTransparentWhenClimbing;
   private final ConfigValue<TurningMode> turningModeWhenUsingItem;
   private final ConfigValue<TurningMode> turningModeWhenAttacking;
   private final ConfigValue<TurningMode> turningModeWhenInteraction;
   private final ConfigValue<TurningMode> turningModeWhenPicking;
   private final IntValue turningLockTime;
   private final DoubleValue turningSpeedMultiplier;
   private final BooleanValue isPlayerXRotTurningWithCamera;
   private final BooleanValue isPlayerXRotTurningToCamera;
   private final BooleanValue isPlayerYRotTurningWithCamera;
   private final DoubleValue playerYRotTurnAngleLimit;

   protected PlayerConfig(Builder builder) {
      builder.push("player");
      this.hidePlayerWhenLookingUpAngle = builder.comment("The angle at which the player will no longer be rendered when looking up. Set to 0 to disable.")
         .translation("lamplight.tpcam.configuration.player.hide_player_when_looking_up_angle")
         .defineInRange("hide_player_when_looking_up_angle", 0.0, 0.0, 90.0);
      builder.push("transparency");
      this.playerTransparency = builder.comment(
            "Whether to adjust the player model transparency when view is obstructed. Changing this value may require a game restart to take full effect."
         )
         .translation("lamplight.tpcam.configuration.player.transparency.adjust_transparency")
         .gameRestart()
         .define("adjust_transparency", true);
      this.isPlayerTransparentWhenAiming = builder.comment(
            "Whether to turn the player model transparent when aiming. This config option only applies when adjust player transparency is enabled."
         )
         .translation("lamplight.tpcam.configuration.player.transparency.when_aiming")
         .define("when_aiming", false);
      this.isPlayerTransparentWhenClimbing = builder.comment(
            "Whether to turn the player model transparent when climbing. This config option only applies when adjust player transparency is enabled."
         )
         .translation("lamplight.tpcam.configuration.player.transparency.when_climbing")
         .define("when_climbing", false);
      builder.pop();
      builder.push("turning");
      this.turningModeWhenUsingItem = builder.comment(
            "Whether to turn the player when using an item. This config option only applies when camera is decoupled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.when_using_item")
         .defineEnum("when_using_item", TurningMode.ALWAYS, TurningMode.values());
      this.turningModeWhenAttacking = builder.comment("Whether to turn the player when attacking. This config option only applies when camera is decoupled.")
         .translation("lamplight.tpcam.configuration.player.turning.when_attacking")
         .defineEnum("when_attacking", TurningMode.REQUIRES_TARGET, TurningMode.values());
      this.turningModeWhenInteraction = builder.comment(
            "Whether to turn the player when interacting with blocks. This config option only applies when camera is decoupled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.when_interacting")
         .defineEnum("when_interacting", TurningMode.ALWAYS, TurningMode.values());
      this.turningModeWhenPicking = builder.comment(
            "Whether to turn the player when picking blocks or entities. This config option only applies when camera is decoupled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.when_picking")
         .defineEnum("when_picking", TurningMode.ALWAYS, TurningMode.values());
      this.turningLockTime = builder.comment(
            "The time in ticks the player will remain turned after the interaction has ended. Set to 0 to disable. This config option only applies when camera is decoupled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.turning_lock_time")
         .defineInRange("turning_lock_time", 4, 0, Integer.MAX_VALUE);
      this.turningSpeedMultiplier = builder.comment("The speed multiplier at which the player rotation converges to the movement direction of the player.")
         .translation("lamplight.tpcam.configuration.player.turning.turning_speed_multiplier")
         .defineInRange("turning_speed_multiplier", 0.25, 0.05F, 1.0);
      this.isPlayerXRotTurningWithCamera = builder.comment(
            "Whether the x-rot of the player turns with the camera. This config option only applies when camera is decoupled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.turn_player_x_rot_with_camera")
         .define("turn_player_x_rot_with_camera", true);
      this.isPlayerXRotTurningToCamera = builder.comment(
            "Whether the x-rot of the player turns such that it is always facing the camera. This config option only applies when camera is decoupled and player x-rot turning with camera is enabled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.turn_player_x_rot_to_camera")
         .define("turn_player_x_rot_to_camera", false);
      this.isPlayerYRotTurningWithCamera = builder.comment(
            "Whether the y-rot of the player turns with the camera. This config option only applies when camera is decoupled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.turn_player_y_rot_with_camera")
         .define("turn_player_y_rot_with_camera", true);
      this.playerYRotTurnAngleLimit = builder.comment(
            "The maximum angle to turn the player y-rot with the camera. This config option only applies when 'Turn player y-rot with camera' is enabled."
         )
         .translation("lamplight.tpcam.configuration.player.turning.turn_player_y_rot_angle_limit")
         .defineInRange("turn_player_y_rot_angle_limit", 90.0, 0.0, 180.0);
      builder.pop();
      builder.pop();
   }

   @Override
   public double getHidePlayerWhenLookingUpAngle() {
      return (Double)this.hidePlayerWhenLookingUpAngle.get();
   }

   @Override
   public boolean isPlayerTransparencyEnabled() {
      return Config.CLIENT_SPEC.isLoaded() ? (Boolean)this.playerTransparency.get() : (Boolean)this.playerTransparency.getDefault();
   }

   @Override
   public boolean isPlayerTransparentWhenAiming() {
      return (Boolean)this.isPlayerTransparentWhenAiming.get();
   }

   @Override
   public boolean isPlayerTransparentWhenClimbing() {
      return (Boolean)this.isPlayerTransparentWhenClimbing.get();
   }

   @Override
   public TurningMode getTurningModeWhenUsingItem() {
      return (TurningMode)this.turningModeWhenUsingItem.get();
   }

   @Override
   public TurningMode getTurningModeWhenAttacking() {
      return (TurningMode)this.turningModeWhenAttacking.get();
   }

   @Override
   public TurningMode getTurningModeWhenInteracting() {
      return (TurningMode)this.turningModeWhenInteraction.get();
   }

   @Override
   public TurningMode getTurningModeWhenPicking() {
      return (TurningMode)this.turningModeWhenPicking.get();
   }

   @Override
   public int getTurningLockTime() {
      return (Integer)this.turningLockTime.get();
   }

   @Override
   public double getTurningSpeedMultiplier() {
      return (Double)this.turningSpeedMultiplier.get();
   }

   @Override
   public boolean isPlayerXRotTurningWithCamera() {
      return (Boolean)this.isPlayerXRotTurningWithCamera.get();
   }

   @Override
   public boolean isPlayerXRotTurningToCamera() {
      return (Boolean)this.isPlayerXRotTurningToCamera.get();
   }

   @Override
   public boolean isPlayerYRotTurningWithCamera() {
      return (Boolean)this.isPlayerYRotTurningWithCamera.get();
   }

   @Override
   public double getPlayerYRotTurnAngleLimit() {
      return (Double)this.playerYRotTurnAngleLimit.get();
   }
}
