package com.aura.lamplight.picturesque.tpcam.client;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import com.aura.lamplight.picturesque.tpcam.api.config.IClientConfig;
import com.aura.lamplight.picturesque.tpcam.api.util.EntityHelper;
import com.aura.lamplight.picturesque.tpcam.client.renderer.CameraEntityRenderer;
import com.aura.lamplight.picturesque.tpcam.client.renderer.CrosshairRenderer;
import com.aura.lamplight.picturesque.tpcam.client.world.phys.ObjectPicker;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.config.PerspectiveConfig;
import com.aura.lamplight.picturesque.tpcam.config.PlayerConfig;
import com.aura.lamplight.picturesque.tpcam.event.EventBus;
import com.aura.lamplight.picturesque.tpcam.mixinduck.OptionsDuck;
import com.aura.lamplight.picturesque.tpcam.plugin.BuiltinPlugin;
import com.aura.lamplight.picturesque.tpcam.plugin.PluginContainer;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public class Tpcam implements ITpcam {
   private static Tpcam instance;
   private final TpcamCamera camera = new TpcamCamera(this);
   private final CameraEntityRenderer playerRenderer = new CameraEntityRenderer(this);
   private final CrosshairRenderer crosshairRenderer = new CrosshairRenderer(this);
   private final ObjectPicker objectPicker = new ObjectPicker();
   private final InputHandler inputHandler = new InputHandler(this);
   private boolean isTpcam;
   private boolean isTemporaryFirstPerson;
   private boolean isAiming;
   private boolean isCameraDecoupled;
   private boolean isFreeLooking;
   private int turningLockTime;
   private boolean isPlayerRotationUpdateRequired;
   private float playerXRotO;
   private float playerYRotO;
   private boolean isLookFollowingCrosshairTarget;
   private EventBus eventBus;

   public void init() {
      this.eventBus = EventBus.create(
         List.of(new PluginContainer("Lamplight", "lamplight", new BuiltinPlugin(), "builtin"))
      );
      PerspectiveConfig perspectiveConfig = Config.CLIENT.getPerspectiveConfig();
      Perspective targetPerspective = perspectiveConfig.getDefaultPerspective();
      if (!targetPerspective.isEnabled(perspectiveConfig)) {
         targetPerspective = targetPerspective.next(perspectiveConfig);
      }

      if (Perspective.current() != targetPerspective) {
         this.changePerspective(targetPerspective);
      }
   }

   public void tick() {
      if (Config.CLIENT.requiresSaving()) {
         Config.CLIENT.save();
      }

      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.gui.screen() == null) {
         this.inputHandler.tick();
      }

      Entity cameraEntity = minecraft.getCameraEntity();
      LocalPlayer player = minecraft.player;
      this.isAiming = computeIsAiming(cameraEntity);
      this.isPlayerRotationUpdateRequired = false;
      this.isCameraDecoupled = computeIsCameraDecoupled(cameraEntity, this.isTpcam, this.isAiming);
      if (this.isTpcam && player != null) {
         this.isLookFollowingCrosshairTarget = computeIsLookFollowingCrosshairTarget(cameraEntity, this.isAiming);
         this.isFreeLooking = InputHandler.FREE_LOOK.isDown() && !this.isAiming;
         this.camera.tick();
         if (!this.isFreeLooking && cameraEntity == player) {
            if (this.isLookFollowingCrosshairTarget()) {
               this.turningLockTime = this.isLookFollowingCrosshairTarget ? Config.CLIENT.getPlayerConfig().getTurningLockTime() : this.turningLockTime - 1;
               this.lookAtCrosshairTargetInternal();
            } else if (!this.isCameraDecoupled) {
               player.setXRot(this.camera.getXRot());
               player.setYRot(this.camera.getYRot());
            }
         }
      } else if (this.isTemporaryFirstPerson && Perspective.current() == Perspective.FIRST_PERSON) {
         this.camera.tick();
      }

      EventHooks.tick();
   }

   public void renderTick(Camera camera, Matrix4fc modelViewMatrix, Matrix4f projectionMatrix, float partialTick) {
      if (Perspective.current() != Perspective.FIRST_PERSON) {
         this.isTemporaryFirstPerson = false;
      }

      if (this.isTpcam) {
         if (EventHooks.isTemporaryFirstPerson()) {
            this.isTemporaryFirstPerson = true;
            this.changePerspective(Perspective.FIRST_PERSON, false);
         }
      } else if (this.isTemporaryFirstPerson && !EventHooks.isTemporaryFirstPerson()) {
         this.changePerspective(Perspective.SHOULDER_SURFING);
      }

      this.camera.renderTick(camera.entity(), partialTick);
      this.crosshairRenderer.renderTick(camera, modelViewMatrix, projectionMatrix, partialTick);
   }

   private static boolean computeIsAiming(Entity cameraEntity) {
      return !(cameraEntity instanceof LivingEntity) ? false : EventHooks.isAiming((LivingEntity)cameraEntity);
   }

   public void lookAtCrosshairTarget() {
      this.turningLockTime = Config.CLIENT.getPlayerConfig().getTurningLockTime();
      this.lookAtCrosshairTargetInternal();
   }

   private void lookAtCrosshairTargetInternal() {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      assert player != null;
      Camera camera = minecraft.gameRenderer.mainCamera();
      double interactionRange = Config.CLIENT.getCrosshairConfig().getCrosshairType().isAimingDecoupled()
         ? 400.0
         : Config.CLIENT.getObjectPickerConfig().getCustomRaytraceDistance();
      PickContext pickContext = new PickContext.Builder(camera).build();
      HitResult hitResult = this.objectPicker.pick(pickContext, interactionRange, 1.0F, player);
      this.lookAtPosition(hitResult.getLocation());
   }

   public void lookAtPosition(Vec3 position) {
      LocalPlayer player = Minecraft.getInstance().player;
      assert player != null;
      this.playerXRotO = player.getXRot();
      this.playerYRotO = player.getYRot();
      this.isPlayerRotationUpdateRequired = true;
      EntityHelper.lookAtTarget(player, position);
      this.camera.setLastMovedYRot(player.getYRot());
   }

   public void updatePlayerRotations() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (this.isPlayerRotationUpdateRequired && player != null) {
         player.xRotO = this.playerXRotO;
         player.yRotO = this.playerYRotO;
      }
   }

   private static boolean computeIsCameraDecoupled(@Nullable Entity cameraEntity, boolean isTpcam, boolean isAiming) {
      if (cameraEntity instanceof LivingEntity living) {
         if (living.isFallFlying()) {
            return false;
         }

         if (living.isSleeping()) {
            return true;
         }
      }

      return isAiming && !Config.CLIENT.getCrosshairConfig().getCrosshairType().isAimingDecoupled()
         ? false
         : isTpcam && Config.CLIENT.getCameraConfig().isCameraDecoupled() && !EventHooks.isForcingCoupledCamera();
   }

   private static boolean computeIsLookFollowingCrosshairTarget(@Nullable Entity cameraEntity, boolean isAiming) {
      if (cameraEntity instanceof LivingEntity living) {
         if (shouldTurnWhenInteracting(living)) {
            return true;
         }

         if (Config.CLIENT.getCrosshairConfig().getCrosshairType().isAimingDecoupled()) {
            if (isAiming) {
               return true;
            }

            if (shouldTurnWhenUsingItem(living)) {
               return true;
            }

            if (shouldTurnWhenAttacking(living)) {
               return true;
            }

            return shouldTurnWhenPicking(living);
         }
      }

      return false;
   }

   protected static boolean shouldTurnWhenUsingItem(LivingEntity cameraEntity) {
      HitResult hitResult = Minecraft.getInstance().hitResult;
      PlayerConfig playerConfig = Config.CLIENT.getPlayerConfig();
      return playerConfig.getTurningModeWhenUsingItem().shouldTurn(hitResult) && EventHooks.isUsingItem(cameraEntity);
   }

   protected static boolean shouldTurnWhenInteracting(LivingEntity cameraEntity) {
      HitResult hitResult = Minecraft.getInstance().hitResult;
      PlayerConfig playerConfig = Config.CLIENT.getPlayerConfig();
      return playerConfig.getTurningModeWhenInteracting().shouldTurn(hitResult) && EventHooks.isInteracting(cameraEntity);
   }

   protected static boolean shouldTurnWhenAttacking(LivingEntity cameraEntity) {
      HitResult hitResult = Minecraft.getInstance().hitResult;
      PlayerConfig playerConfig = Config.CLIENT.getPlayerConfig();
      return playerConfig.getTurningModeWhenAttacking().shouldTurn(hitResult) && EventHooks.isAttacking(cameraEntity);
   }

   protected static boolean shouldTurnWhenPicking(LivingEntity cameraEntity) {
      HitResult hitResult = Minecraft.getInstance().hitResult;
      PlayerConfig playerConfig = Config.CLIENT.getPlayerConfig();
      return playerConfig.getTurningModeWhenPicking().shouldTurn(hitResult) && EventHooks.isPicking(cameraEntity);
   }

   @Override
   public void changePerspective(Perspective perspective) {
      this.changePerspective(perspective, true);
   }

   public void changePerspective(Perspective perspective, boolean lookAtCrosshairTarget) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      boolean wasTpcam = this.isTpcam;
      boolean isTpcam = perspective == Perspective.SHOULDER_SURFING;
      boolean isEnteringTpcam = !wasTpcam && isTpcam;
      boolean isExitingTpcam = wasTpcam && !isTpcam;
      Entity cameraEntity = minecraft.getCameraEntity();
      if (isExitingTpcam && player != null && cameraEntity == player) {
         if (lookAtCrosshairTarget) {
            this.lookAtCrosshairTargetInternal();
         } else {
            player.setXRot(this.camera.getXRot());
            player.setYRot(this.camera.getYRot());
         }
      }

      ((OptionsDuck)minecraft.options).tpcam$setCameraTypeDirect(perspective.getCameraType());
      this.isTpcam = isTpcam;
      if (isEnteringTpcam) {
         this.resetState();
      }

      EventHooks.onPerspectiveChanged(perspective);
   }

   @Override
   public void togglePerspective() {
      Minecraft minecraft = Minecraft.getInstance();
      Perspective current = Perspective.current();
      PerspectiveConfig perspectiveConfig = Config.CLIENT.getPerspectiveConfig();
      Perspective next = current.next(perspectiveConfig);
      this.changePerspective(next);
      boolean isFirstPerson = next.getCameraType().isFirstPerson();
      if (current.getCameraType().isFirstPerson() != isFirstPerson) {
         minecraft.gameRenderer.checkEntityPostEffect(isFirstPerson ? minecraft.getCameraEntity() : null);
      }

      if (perspectiveConfig.isPerspectivePersistent()) {
         perspectiveConfig.setDefaultPerspective(next);
      }
   }

   @Override
   public void toggleCameraCoupling() {
      Config.CLIENT.getCameraConfig().toggleCameraCoupling();
   }

   public void toggleOffsetXPreset() {
      Config.CLIENT.getCameraConfig().toggleOffsetXPreset();
   }

   public void toggleOffsetYPreset() {
      Config.CLIENT.getCameraConfig().toggleOffsetYPreset();
   }

   public void toggleOffsetZPreset() {
      Config.CLIENT.getCameraConfig().toggleOffsetZPreset();
   }

   @Override
   public void swapShoulder() {
      Config.CLIENT.getCameraConfig().swapShoulder();
   }

   @Override
   public boolean isLookFollowingCrosshairTarget() {
      return this.turningLockTime > 0 || this.isLookFollowingCrosshairTarget;
   }

   @Override
   public boolean isTpcam() {
      return this.isTpcam;
   }

   @Override
   public boolean isAiming() {
      return this.isAiming;
   }

   @Override
   public boolean isCameraDecoupled() {
      return this.isCameraDecoupled;
   }

   @Override
   public boolean isFreeLooking() {
      return this.isFreeLooking && this.isTpcam;
   }

   @Override
   public boolean isTemporaryFirstPerson() {
      return this.isTemporaryFirstPerson;
   }

   public void clearTemporaryFirstPerson() {
      this.isTemporaryFirstPerson = false;
   }

   public TpcamCamera getCamera() {
      return this.camera;
   }

   public CameraEntityRenderer getCameraEntityRenderer() {
      return this.playerRenderer;
   }

   public CrosshairRenderer getCrosshairRenderer() {
      return this.crosshairRenderer;
   }

   public ObjectPicker getObjectPicker() {
      return this.objectPicker;
   }

   @Override
   public IClientConfig getClientConfig() {
      return Config.CLIENT;
   }

   public InputHandler getInputHandler() {
      return this.inputHandler;
   }

   public EventBus getEventBus() {
      return this.eventBus;
   }

   public boolean isPlayerRotationUpdateRequired() {
      return this.isPlayerRotationUpdateRequired;
   }

   @Override
   public void resetState() {
      this.camera.resetState();
      this.crosshairRenderer.resetState();
      this.turningLockTime = 0;
   }

   public static Tpcam getInstance() {
      if (instance == null) {
         instance = new Tpcam();
      }
      return instance;
   }
}
