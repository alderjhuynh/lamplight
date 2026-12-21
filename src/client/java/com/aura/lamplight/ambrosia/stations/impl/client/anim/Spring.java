package com.aura.lamplight.ambrosia.stations.impl.client.anim;

import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class Spring {
   private final Vector3f value = new Vector3f();
   private final Vector3f velocity = new Vector3f();
   private final Vector3f scratch = new Vector3f();
   private float halfLife;

   public Spring(float halfLife) {
      this.halfLife = halfLife;
   }

   public void setHalfLife(float seconds) {
      this.halfLife = seconds;
   }

   public void snap(Vector3fc to) {
      this.value.set(to);
      this.velocity.zero();
   }

   public Vector3fc update(Vector3fc target, float dt) {
      if (dt <= 0.0F) {
         return this.value;
      }

      float y = (float)(2.0 * Math.log(2.0) / Math.max(this.halfLife, 1.0E-4F));
      float decay = (float)Math.exp(-y * dt);
      Vector3f j0 = this.scratch.set(this.value).sub(target);
      float j1x = this.velocity.x + j0.x * y;
      float j1y = this.velocity.y + j0.y * y;
      float j1z = this.velocity.z + j0.z * y;
      this.value.set(decay * (j0.x + j1x * dt) + target.x(), decay * (j0.y + j1y * dt) + target.y(), decay * (j0.z + j1z * dt) + target.z());
      this.velocity.set(decay * (this.velocity.x - j1x * y * dt), decay * (this.velocity.y - j1y * y * dt), decay * (this.velocity.z - j1z * y * dt));
      return this.value;
   }

   public Vector3fc value() {
      return this.value;
   }

   public Vector3fc velocity() {
      return this.velocity;
   }
}
