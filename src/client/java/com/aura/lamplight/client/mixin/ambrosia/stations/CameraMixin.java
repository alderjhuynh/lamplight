package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimation;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Beds;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, priority = 2000)
abstract class CameraMixin {
   private static final double BODY_CLEARANCE = 0.75;
   @Shadow
   private Entity entity;
   @Shadow
   private boolean detached;
   @Shadow
   @Final
   private Quaternionf rotation;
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
   private float fov;
   @Unique
   private boolean stations$aligning;

   @Shadow
   protected abstract void setPosition(Vec3 var1);

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Shadow
   public abstract Vec3 position();

   @Shadow
   public abstract float xRot();

   @Shadow
   public abstract float yRot();

   @Inject(method = "alignWithEntity", at = @At("HEAD"))
   private void stations$beginAlign(float partialTicks, CallbackInfo ci) {
      this.stations$aligning = true;
   }

   @Inject(method = "alignWithEntity", at = @At("TAIL"))
   private void stations$focusCamera(float partialTicks, CallbackInfo ci) {
      this.stations$aligning = false;
      this.stations$placeAfterAlign();
   }

   @Inject(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V", shift = Shift.AFTER))
   private void stations$endAlign(CallbackInfo ci) {
      if (this.stations$aligning) {
         this.stations$aligning = false;
         this.stations$placeAfterAlign();
      }
   }

   @Unique
   private void stations$placeAfterAlign() {
      BodyAnimator.get().frame();
      Motions.get().frame();
      FocusController focus = FocusController.get();
      boolean detachedView = this.detached;
      if (!focus.isActive()) {
         this.stations$giveInMotion(detachedView);
         this.stations$goToBed(this.entity, detachedView);
      } else {
         focus.frame();
         Vec3 eye = this.position();
         float eyeYaw = this.yRot();
         float eyePitch = this.xRot();
         Quaternionf eyeRotation = new Quaternionf(this.rotation);
         FocusController.CameraPose pose = focus.cameraPose(eye, eyeYaw, eyePitch);
         if (pose != null) {
            this.setRotation(pose.yaw(), pose.pitch());
            this.keepTilt(eyeRotation, eyeYaw, eyePitch, focus.eyeShare());
            this.setPosition(pose.position());
            Vec3 head = eye;
            BodyAnimation drawn = BodyAnimator.get().of(this.entity);
            if (drawn != null) {
               head = eye.add(drawn.offset());
            }

            this.detached = !focus.options().hidePlayer() && BodyAnimator.get().drawsSelf(focus, detachedView, pose.position().distanceToSqr(head) > 0.5625);
            if (this.detached && focus.station() != null && focus.station().isHeld()) {
               this.detached = false;
            }
         }
      }
   }

   private void keepTilt(Quaternionf eyeRotation, float eyeYaw, float eyePitch, float share) {
      if (!(share <= 0.0F)) {
         float toRadians = (float) (Math.PI / 180.0);
         Quaternionf level = new Quaternionf().rotationYXZ((float) Math.PI - eyeYaw * toRadians, -eyePitch * toRadians, 0.0F);
         Quaternionf tilt = eyeRotation.mul(level.conjugate(), new Quaternionf());
         if (!(Math.abs(Math.abs(tilt.w) - 1.0F) < 1.0E-6F)) {
            Quaternionf turn = new Quaternionf().slerp(tilt, share).mul(this.rotation);
            this.rotation.set(turn);
            this.forwards.set(0.0F, 0.0F, -1.0F).rotate(turn);
            this.up.set(0.0F, 1.0F, 0.0F).rotate(turn);
            this.left.set(-1.0F, 0.0F, 0.0F).rotate(turn);
         }
      }
   }

   @Inject(method = "update", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Camera;fov:F", opcode = 181, shift = Shift.AFTER))
   private void stations$focusFov(DeltaTracker deltaTracker, CallbackInfo ci) {
      FocusController focus = FocusController.get();
      if (focus.isActive()) {
         this.fov = (float)focus.fov(this.fov);
      }

      Motions.get().setFov(this.fov);
   }

   @Inject(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = Shift.AFTER), require = 0)
   private void stations$toBedFromOutside(float partialTicks, CallbackInfo ci) {
      boolean detachedView = !Minecraft.getInstance().options.getCameraType().isFirstPerson();
      double[] moved = Beds.get().pivot(this.entity, this.position(), this.yRot(), this.xRot(), detachedView);
      if (moved != null) {
         this.setRotation((float)moved[1], (float)moved[0]);
         this.setPosition(new Vec3(moved[2], moved[3], moved[4]));
      }
   }

   @Unique
   private void stations$goToBed(Entity entity, boolean detachedView) {
      float eyeYaw = this.yRot();
      float eyePitch = this.xRot();
      double[] moved = Beds.get().view(entity, this.position(), eyeYaw, eyePitch, detachedView);
      if (moved != null) {
         Quaternionf eyeRotation = new Quaternionf(this.rotation);
         this.setRotation((float)moved[1], (float)moved[0]);
         this.keepTilt(eyeRotation, eyeYaw, eyePitch, 1.0F);
         this.setPosition(new Vec3(moved[2], moved[3], moved[4]));
      }
   }

   @Unique
   private void stations$giveInMotion(boolean detachedView) {
      float[] moved = detachedView ? null : Motions.get().camera(this.yRot(), this.xRot(), this.position());
      if (moved != null) {
         this.setRotation(this.yRot() + moved[1], this.xRot() + moved[0]);
         this.setPosition(this.position().add(new Vec3(this.forwards).scale(moved[3])).add(0.0, moved[4], 0.0));
      }
   }
}
