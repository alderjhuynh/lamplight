package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGait;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import net.minecraft.util.Mth;

final class LivelyWay {
   private static final float SETTING_OFF = 2.4F;
   private static final float SLOWING = 2.1F;
   private static final int SAMPLES = 24;
   private float fromAngle;
   private float span;
   private float fromRadius;
   private float toRadius;
   private float bend;
   private float length;
   private final float[] along = new float[25];
   private float travelled;
   private float speed;
   private float top;
   private float waitLeft;
   private float pauseAt = -1.0F;
   private float pauseLeft;
   private PlayerGait gait = PlayerGait.WALK;

   void plan(float fromAngle, float span, float fromRadius, float toRadius, float bend, PlayerGait gait, float top, float wait) {
      this.fromAngle = fromAngle;
      this.span = span;
      this.fromRadius = fromRadius;
      this.toRadius = toRadius;
      this.bend = bend;
      this.gait = gait;
      this.top = top;
      this.waitLeft = wait;
      this.travelled = 0.0F;
      this.pauseAt = -1.0F;
      this.pauseLeft = 0.0F;
      this.speed = Math.min(this.speed, top);
      float sum = 0.0F;
      this.along[0] = 0.0F;
      double lastX = this.x(0.0F);
      double lastZ = this.z(0.0F);

      for (int i = 1; i <= 24; i++) {
         float u = i / 24.0F;
         double x = this.x(u);
         double z = this.z(u);
         sum += (float)Math.hypot(x - lastX, z - lastZ);
         this.along[i] = sum;
         lastX = x;
         lastZ = z;
      }

      this.length = sum;
   }

   void pauseHalfWay(float seconds) {
      this.pauseAt = this.length * 0.5F;
      this.pauseLeft = seconds;
   }

   float advance(float dt) {
      if (this.waitLeft > 0.0F) {
         this.waitLeft -= dt;
         return 0.0F;
      }

      float left = this.length - this.travelled;
      if (left <= 1.0E-4F) {
         this.travelled = this.length;
         this.speed = 0.0F;
         return 0.0F;
      }

      float stopAt = left;
      if (this.pauseAt >= 0.0F && this.travelled < this.pauseAt) {
         stopAt = this.pauseAt - this.travelled;
      } else if (this.pauseAt >= 0.0F && this.pauseLeft > 0.0F && this.travelled >= this.pauseAt - 0.001F) {
         this.pauseLeft -= dt;
         this.speed = 0.0F;
         if (this.pauseLeft <= 0.0F) {
            this.pauseAt = -1.0F;
         }

         return 0.0F;
      }

      float wanted = Math.min(this.top, (float)Math.sqrt(4.2F * Math.max(stopAt, 0.0F)) + 0.08F);
      this.speed = this.speed < wanted ? Math.min(wanted, this.speed + 2.4F * dt) : Math.max(wanted, this.speed - 3.36F * dt);
      float step = Math.min(this.speed * dt, Math.min(left, stopAt + 1.0E-4F));
      this.travelled += step;
      return step;
   }

   boolean done() {
      return this.travelled >= this.length - 1.0E-4F && this.waitLeft <= 0.0F;
   }

   boolean pausing() {
      return this.pauseAt >= 0.0F && this.pauseLeft > 0.0F && this.travelled >= this.pauseAt - 0.001F;
   }

   boolean noticing() {
      return this.waitLeft > 0.0F;
   }

   float share() {
      return this.length <= 1.0E-4F ? 1.0F : Clamp.clamp(this.travelled / this.length, 0.0F, 1.0F);
   }

   float length() {
      return this.length;
   }

   float speed() {
      return this.speed;
   }

   float top() {
      return this.top;
   }

   PlayerGait gait() {
      return this.gait;
   }

   float angle() {
      return this.fromAngle + this.span * this.u();
   }

   float radius() {
      return this.radius(this.u());
   }

   private float u() {
      if (this.length <= 1.0E-4F) {
         return 1.0F;
      }

      for (int i = 1; i <= 24; i++) {
         if (this.along[i] >= this.travelled) {
            float piece = this.along[i] - this.along[i - 1];
            float into = piece <= 1.0E-6F ? 1.0F : (this.travelled - this.along[i - 1]) / piece;
            return (i - 1 + into) / 24.0F;
         }
      }

      return 1.0F;
   }

   private float radius(float u) {
      float eased = u * u * (3.0F - 2.0F * u);
      return Mth.lerp(eased, this.fromRadius, this.toRadius) + this.bend * Mth.sin((float) Math.PI * u);
   }

   private double x(float u) {
      return Mth.cos((this.fromAngle + this.span * u) * (float) (Math.PI / 180.0)) * this.radius(u);
   }

   private double z(float u) {
      return Mth.sin((this.fromAngle + this.span * u) * (float) (Math.PI / 180.0)) * this.radius(u);
   }
}
