package com.aura.lamplight.ambrosia.stations.impl.client.body;

import org.joml.Vector3f;
import org.joml.Vector3fc;

final class BodySpring {
   private static final float STEP = 0.004166667F;
   private final Vector3f value = new Vector3f();
   private final Vector3f velocity = new Vector3f();
   private boolean placed;

   void snap(Vector3fc to) {
      this.value.set(to);
      this.velocity.zero();
      this.placed = true;
   }

   boolean isPlaced() {
      return this.placed;
   }

   Vector3fc update(Vector3fc goal, float dt, float frequency, float damping) {
      if (!this.placed) {
         this.snap(goal);
         return this.value;
      }

      float omega = (float) (Math.PI * 2) * frequency;
      float left = Math.min(dt, 0.1F);

      while (left > 0.0F) {
         float step = Math.min(left, 0.004166667F);
         left -= step;
         float ax = -omega * omega * (this.value.x - goal.x()) - 2.0F * damping * omega * this.velocity.x;
         float ay = -omega * omega * (this.value.y - goal.y()) - 2.0F * damping * omega * this.velocity.y;
         float az = -omega * omega * (this.value.z - goal.z()) - 2.0F * damping * omega * this.velocity.z;
         this.velocity.add(ax * step, ay * step, az * step);
         this.value.add(this.velocity.x * step, this.velocity.y * step, this.velocity.z * step);
      }

      return this.value;
   }

   Vector3fc value() {
      return this.value;
   }
}
