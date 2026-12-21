package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class MotionView {
   private static final double HAND_TAN = Math.tan(Math.toRadians(35.0));
   private final Vec3 eye;
   private final Vec3 left;
   private final Vec3 up;
   private final Vec3 look;
   private final Quaternionf turn;
   private final float ratio;

   MotionView(Camera camera, double fov) {
      this.eye = camera.position();
      this.left = new Vec3(camera.leftVector());
      this.up = new Vec3(camera.upVector());
      this.look = new Vec3(camera.forwardVector());
      this.turn = new Quaternionf(camera.rotation());
      this.ratio = (float)(HAND_TAN / Math.tan(Math.toRadians(Math.max(10.0, Math.min(fov, 160.0)) * 0.5)));
   }

   Vec3 eye() {
      return this.eye;
   }

   Quaternionf turn() {
      return new Quaternionf(this.turn);
   }

   Vector3f toView(Vec3 world) {
      Vec3 from = world.subtract(this.eye);
      return new Vector3f((float)(-from.dot(this.left)), (float)from.dot(this.up), (float)from.dot(this.look));
   }

   Vec3 fromHand(Vector3f hand) {
      return this.eye.add(this.left.scale(-hand.x / this.ratio)).add(this.up.scale(hand.y / this.ratio)).add(this.look.scale(hand.z));
   }

   Vector3f toHand(Vector3f view, float depth) {
      float z = Math.max(view.z, 0.2F);
      float x = clamp(view.x / z, 0.9F);
      float y = clamp(view.y / z, 0.7F);
      return new Vector3f(x * depth * this.ratio, y * depth * this.ratio, depth);
   }

   private static float clamp(float value, float most) {
      return Math.max(-most, Math.min(value, most));
   }
}
