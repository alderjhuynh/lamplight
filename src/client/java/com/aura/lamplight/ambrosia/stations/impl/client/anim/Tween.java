package com.aura.lamplight.ambrosia.stations.impl.client.anim;

import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class Tween {
   private final Vector3f from = new Vector3f();
   private final Vector3f to = new Vector3f();
   private final Vector3f current = new Vector3f();
   private float elapsed;
   private float duration;
   private float arc;

   public Tween(float x, float y, float z) {
      this.from.set(x, y, z);
      this.to.set(x, y, z);
      this.current.set(x, y, z);
   }

   public boolean start(float x, float y, float z, float seconds) {
      return this.start(x, y, z, seconds, 0.0F);
   }

   public boolean start(float x, float y, float z, float seconds, float height) {
      boolean there = this.current.x == x && this.current.y == y && this.current.z == z;
      this.arc = height;
      this.from.set(this.current);
      this.to.set(x, y, z);
      this.elapsed = 0.0F;
      this.duration = Math.max(seconds, 0.0F);
      if (this.duration == 0.0F) {
         this.current.set(this.to);
         return !there;
      } else {
         return !there || height != 0.0F;
      }
   }

   public boolean isRunning() {
      return this.elapsed < this.duration;
   }

   public Vector3fc update(float dt) {
      if (this.elapsed < this.duration) {
         this.elapsed = Math.min(this.elapsed + dt, this.duration);
         float t = Easing.inOutCubic(this.elapsed / this.duration);
         this.from.lerp(this.to, t, this.current);
         this.current.y = this.current.y + this.arc * (float)Math.sin(Math.PI * this.elapsed / this.duration);
      }

      return this.current;
   }

   public Vector3fc value() {
      return this.current;
   }

   public boolean isMoving() {
      return this.elapsed < this.duration;
   }
}
