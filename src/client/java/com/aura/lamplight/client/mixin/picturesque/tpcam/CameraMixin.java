package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.api.math.Vec2f;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.client.TpcamCamera;
import com.aura.lamplight.picturesque.tpcam.config.CameraConfig;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.mixinduck.CameraDuck;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin implements CameraDuck {
   @Shadow
   @Final
   private static Vector3fc FORWARDS;
   @Shadow
   @Final
   private static Vector3fc UP;
   @Shadow
   @Final
   private static Vector3fc LEFT;
   @Shadow
   private @Nullable Level level;
   @Shadow
   private @Nullable Entity entity;
   @Shadow
   @Final
   private Vector3f forwards;
   @Shadow
   @Final
   private Vector3f up;
   @Shadow
   @Final
   private Vector3f left;
   @Shadow
   private float xRot;
   @Shadow
   private float yRot;
   @Unique
   private float zRot;
   @Shadow
   @Final
   private Quaternionf rotation;

   @Shadow
   abstract void move(float var1, float var2, float var3);

   @Shadow
   abstract void setRotation(float var1, float var2);

   @Inject(method = "alignWithEntity", at = @At("HEAD"))
   private void setupRotations(CallbackInfo ci) {
      this.tpcam$setZRot(0.0F);
   }

   @Inject(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = Shift.AFTER, ordinal = 0))
   private void setupRotations(float partialTick, CallbackInfo ci) {
      if (!(this.entity instanceof LivingEntity livingEntity && livingEntity.isSleeping())) {
         Tpcam instance = Tpcam.getInstance();
         if (Perspective.SHOULDER_SURFING == Perspective.current()) {
            Vec2f rotation = instance.getCamera().getRenderRotation();
            this.setRotation(rotation.y(), rotation.x());
         } else if (instance.isTemporaryFirstPerson()) {
            TpcamCamera camera = instance.getCamera();
            camera.setup((Camera)(Object)this, this.level, partialTick, this.entity);
         }
      }
   }

   @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0))
   private void setupPosition(Camera cameraIn, float x, float y, float z, float partialTick) {
      if (Perspective.SHOULDER_SURFING == Perspective.current() && !(this.entity instanceof LivingEntity livingEntity && livingEntity.isSleeping())) {
         TpcamCamera camera = Tpcam.getInstance().getCamera();
         camera.setup(cameraIn, this.level, partialTick, this.entity);
         Vec3 cameraOffset = camera.getRenderOffset();
         this.move((float)(-cameraOffset.z()), (float)cameraOffset.y(), (float)(-cameraOffset.x()));
         Vec2f sway = camera.calcCameraSway(this.entity, partialTick);
         if (!Vec2f.ZERO.equals(sway)) {
            this.tpcam$rotate(sway.x(), 0.0F, sway.y());
         }
      } else {
         this.move(x, y, z);
      }
   }

   @Unique
   private void tpcam$rotate(float xRot, float yRot, float zRot) {
      this.xRot += xRot;
      this.yRot += yRot;
      this.zRot += zRot;
      this.rotation
         .rotationYXZ((float) Math.PI - this.yRot * (float) (Math.PI / 180.0), -this.xRot * (float) (Math.PI / 180.0), -this.zRot * (float) (Math.PI / 180.0));
      FORWARDS.rotate(this.rotation, this.forwards);
      UP.rotate(this.rotation, this.up);
      LEFT.rotate(this.rotation, this.left);
   }

   @ModifyVariable(method = "calculateFov", at = @At(value = "TAIL", shift = Shift.BY, by = -2), ordinal = 1)
   private float calculateFov(float lerpedFov) {
      CameraConfig config = Config.CLIENT.getCameraConfig();
      return ITpcam.getInstance().isTpcam() && config.isFovOverrideEnabled()
         ? config.getFovOverride() / ((Integer)Minecraft.getInstance().options.fov().get()).intValue() * lerpedFov
         : lerpedFov;
   }

   @Override
   public float tpcam$getZRot() {
      return this.zRot;
   }

   @Override
   public void tpcam$setZRot(float zRot) {
      this.zRot = zRot;
   }
}
