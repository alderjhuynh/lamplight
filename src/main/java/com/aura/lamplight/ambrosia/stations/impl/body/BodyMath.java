package com.aura.lamplight.ambrosia.stations.impl.body;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class BodyMath {
   public static final float PIXEL = 0.05859375F;
   public static final float HIP_HEIGHT = 12.0F;
   public static final float SHOULDER_RISE = 10.0F;
   public static final float NECK_RISE = 12.0F;
   public static final float SHOULDER_SIDE = 5.0F;
   public static final float ARM_AXIS = 1.0F;
   public static final float ARM_LENGTH = 9.5F;
   public static final float EYE_RISE = 4.0F;
   private static final float LEAN_BACK = (float)Math.toRadians(8.0);
   private static final Vector3fc DOWN = new Vector3f(0.0F, 1.0F, 0.0F);
   private static final int RISE_STEPS = 8;
   private static final int LEAN_STEPS = 6;
   private static final float COST_INSIDE = 3.0F;
   private static final float COST_STRETCH = 0.5F;
   private static final float COST_OUT_OF_REACH = 4.0F;
   private static final float COST_SHORT = 0.5F;
   private static final float COST_RISE = 0.25F;
   private static final float COST_RAISED = 0.6F;
   private static final float COST_HEAD = 3.0F;
   public static final float HEAD_RISE = 4.0F;
   public static final float HEAD_CLEAR = 7.0F;
   private static final float COST_LEAN = 16.0F;
   private static final float HAND_ROOM = 3.5F;
   public static final float RISE_HOLDS = 1.5F;
   public static final float NEAR = 22.0F;
   private static final float REACH_ABOVE = 0.5F;
   private static final float REACH_BELOW = 8.0F;
   private static final float ON_THE_GROUND = 2.0F;
   public static final float RISE_LEAST = 2.6F;
   public static final float RISE_OVER = 12.0F;
   public static final float TOOL_LENGTH = 11.0F;
   private static final float TOOL_STEP = 4.0F;
   public static final float TOOL_HANGS = 20.0F;
   public static final float ARM_ROOM = 1.5F;
   private static final float CLEAR_FROM = 4.0F;
   private static final int CLEAR_POINTS = 5;
   private static final float CLEAR_STEP = (float)Math.toRadians(3.0);
   private static final int CLEAR_STEPS = 40;
   private static final int CLEAR_REFINE = 5;
   private static final float[] TORSO_BOX = new float[]{-4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 2.0F};
   private static final float[] HEAD_BOX = new float[]{-4.0F, -8.0F, -4.0F, 4.0F, 0.0F, 4.0F};
   private static final float EXIT_BLEND = 0.75F;
   public static final float WALK_ACCELERATION = 4.0F;
   public static final float WALK_PEAK = 1.875F;
   public static final float WALK_LEAST = 0.45F;

   private BodyMath() {
   }

   public static Matrix3f torso(float lean, float twist, float tilt, Matrix3f dest) {
      return dest.identity().rotateZ(tilt).rotateY(-twist).rotateX(lean);
   }

   public static Vector3f onTorso(Matrix3f torso, Vector3fc hip, float x, float y, Vector3f dest) {
      return torso.transform(dest.set(x, y, 0.0F)).add(hip);
   }

   public static Vector3f shoulder(Matrix3f torso, Vector3fc hip, int side, Vector3f dest) {
      return onTorso(torso, hip, side * 6.0F, 10.0F, dest);
   }

   public static BodyMath.Reach solve(
      Vector3fc hand,
      int side,
      Vector3fc hip,
      float baseLean,
      float baseTwist,
      float tilt,
      float maxLean,
      float maxTwist,
      float minStretch,
      float maxStretch,
      BodyMath.Reach out
   ) {
      Matrix3f torso = new Matrix3f();
      Vector3f shoulder = new Vector3f();
      shoulder(torso(baseLean, baseTwist, tilt, torso), hip, side, shoulder);
      float upright = shoulder.distance(hand);
      float need = smoothstep(6.65F, 12.349999F, upright);
      float azimuth = (float)Math.atan2(-(hand.x() - shoulder.x), Math.max(hand.z() - hip.z(), 1.0F));
      float twist = baseTwist + clamp(azimuth * 0.5F * need, -maxTwist, maxTwist);
      float lean = baseLean;
      float far = Math.max(maxLean, baseLean);
      if (upright > 9.5F) {
         float atFar = shoulder(torso(far, twist, tilt, torso), hip, side, shoulder).distance(hand);
         float atBase = shoulder(torso(baseLean, twist, tilt, torso), hip, side, shoulder).distance(hand);
         if (atFar >= atBase) {
            lean = baseLean;
         } else if (atFar > 9.5F) {
            lean = far;
         } else {
            float low = baseLean;
            float high = far;

            for (int i = 0; i < 16; i++) {
               float mid = (low + high) * 0.5F;
               if (shoulder(torso(mid, twist, tilt, torso), hip, side, shoulder).distance(hand) > 9.5F) {
                  low = mid;
               } else {
                  high = mid;
               }
            }

            lean = high;
         }
      } else if (upright < minStretch * 9.5F) {
         lean = baseLean - Math.min(LEAN_BACK, (minStretch * 9.5F - upright) / 9.5F);
      }

      out.lean = lean;
      out.twist = twist;
      aim(hand, side, hip, lean, twist, tilt, minStretch, maxStretch, out);
      return out;
   }

   public static BodyMath.Reach solve(
      Vector3fc hand,
      int side,
      Vector3fc hip,
      float baseLean,
      float baseTwist,
      float tilt,
      float maxLean,
      float maxTwist,
      float minStretch,
      float maxStretch,
      float maxRise,
      BodyMath.Obstacle obstacle,
      BodyMath.Reach out
   ) {
      Vector3f lifted = new Vector3f();
      BodyMath.Reach trial = new BodyMath.Reach();
      Vector3f wrist = new Vector3f();
      Matrix3f torso = new Matrix3f();
      Vector3f head = new Vector3f();
      shoulder(torso(baseLean, baseTwist, tilt, new Matrix3f()), hip, side, trial.shoulder);
      float need = smoothstep(6.65F, 12.349999F, trial.shoulder.distance(hand));
      float azimuth = (float)Math.atan2(-(hand.x() - trial.shoulder.x), Math.max(hand.z() - hip.z(), 1.0F));
      float twist = baseTwist + clamp(azimuth * 0.5F * need, -maxTwist, maxTwist);
      float far = Math.max(maxLean, baseLean);
      int rises = maxRise > 0.01F ? 8 : 0;
      int leans = far - baseLean > 0.001F ? 6 : 0;
      float best = Float.MAX_VALUE;

      for (int r = 0; r <= rises; r++) {
         float rise = rises == 0 ? 0.0F : maxRise * r / rises;
         lifted.set(hip).add(0.0F, rise, 0.0F);

         for (int l = 0; l <= leans + 2; l++) {
            float lean = l <= leans ? (leans == 0 ? baseLean : baseLean + (far - baseLean) * l / leans) : baseLean - LEAN_BACK * (l - leans) * 0.5F;
            aim(hand, side, lifted, lean, twist, tilt, minStretch, maxStretch, trial);
            float cost = 0.25F * rise
               + 16.0F * Math.abs(lean - baseLean)
               + 0.5F * Math.max(0.0F, Math.min(trial.raw, maxStretch) - 1.0F) * 9.5F
               + 4.0F * Math.max(0.0F, trial.raw - maxStretch) * 9.5F
               + 0.5F * Math.max(0.0F, minStretch - trial.raw) * 9.5F;
            onTorso(torso(lean, twist, tilt, torso), lifted, 0.0F, 16.0F, head);
            cost += 0.6F * Math.max(0.0F, hand.y() - trial.shoulder.y) + 3.0F * Math.max(0.0F, 7.0F - fromLine(head, trial.shoulder, hand));
            if (obstacle != null) {
               cost += 3.0F * obstacle.inside(trial.shoulder, wrist(trial.shoulder, hand, wrist));
            }

            if (cost < best - 0.001F) {
               best = cost;
               out.lean = lean;
               out.twist = twist;
               out.rise = rise;
               out.shoulder.set(trial.shoulder);
               out.direction.set(trial.direction);
               out.stretch = trial.stretch;
               out.raw = trial.raw;
               out.reached = trial.reached;
            }
         }
      }

      return out;
   }

   public static float toolPitch(float wanted, Vector3fc palm, float length, BodyMath.Obstacle obstacle) {
      if (obstacle == null) {
         return wanted;
      }

      Vector3f tip = new Vector3f();

      for (float pitch = wanted; pitch > -20.0F; pitch -= 4.0F) {
         float radians = (float)Math.toRadians(pitch + 20.0F);
         tip.set(palm).add(0.0F, -((float)Math.sin(radians)) * length, (float)Math.cos(radians) * length);
         if (obstacle.inside(palm, tip) < 0.25F) {
            return pitch;
         }
      }

      return Math.min(wanted, -20.0F);
   }

   public static float fromLine(Vector3fc point, Vector3fc from, Vector3fc to) {
      float dx = to.x() - from.x();
      float dy = to.y() - from.y();
      float dz = to.z() - from.z();
      float length = dx * dx + dy * dy + dz * dz;
      float t = length < 1.0E-6F ? 0.0F : clamp(((point.x() - from.x()) * dx + (point.y() - from.y()) * dy + (point.z() - from.z()) * dz) / length, 0.0F, 1.0F);
      float x = from.x() + dx * t - point.x();
      float y = from.y() + dy * t - point.y();
      float z = from.z() + dz * t - point.z();
      return (float)Math.sqrt(x * x + y * y + z * z);
   }

   public static Vector3f clearOfHead(Vector3f hand, Vector3fc head, float room) {
      float dx = hand.x - head.x();
      float dy = hand.y - head.y();
      float dz = hand.z - head.z();
      float distance = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (distance >= room) {
         return hand;
      }

      if (distance < 0.5F) {
         return hand.set(head.x(), head.y() - room * 0.6F, head.z() + room * 0.8F);
      }

      float out = room / distance;
      return hand.set(head.x() + dx * out, head.y() + dy * out, head.z() + dz * out);
   }

   public static Vector3f wrist(Vector3fc shoulder, Vector3fc hand, Vector3f dest) {
      float dx = shoulder.x() - hand.x();
      float dz = shoulder.z() - hand.z();
      float level = (float)Math.sqrt(dx * dx + dz * dz);
      float share = level <= 3.5F ? 1.0F : 3.5F / level;
      return dest.set(hand).lerp(shoulder, share);
   }

   public static float insideBox(
      double fromX,
      double fromY,
      double fromZ,
      double toX,
      double toY,
      double toZ,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ
   ) {
      double enter = 0.0;
      double leave = 1.0;
      double[] from = new double[]{fromX, fromY, fromZ};
      double[] step = new double[]{toX - fromX, toY - fromY, toZ - fromZ};
      double[] min = new double[]{minX, minY, minZ};
      double[] max = new double[]{maxX, maxY, maxZ};

      for (int axis = 0; axis < 3; axis++) {
         if (Math.abs(step[axis]) < 1.0E-9) {
            if (from[axis] < min[axis] || from[axis] > max[axis]) {
               return 0.0F;
            }
         } else {
            double a = (min[axis] - from[axis]) / step[axis];
            double b = (max[axis] - from[axis]) / step[axis];
            enter = Math.max(enter, Math.min(a, b));
            leave = Math.min(leave, Math.max(a, b));
            if (leave <= enter) {
               return 0.0F;
            }
         }
      }

      return (float)((leave - enter) * Math.sqrt(step[0] * step[0] + step[1] * step[1] + step[2] * step[2]));
   }

   public static BodyMath.Reach aim(
      Vector3fc hand, int side, Vector3fc hip, float lean, float twist, float tilt, float minStretch, float maxStretch, BodyMath.Reach out
   ) {
      shoulder(torso(lean, twist, tilt, new Matrix3f()), hip, side, out.shoulder);
      out.direction.set(hand).sub(out.shoulder);
      float distance = out.direction.length();
      if (distance < 1.0E-4F) {
         out.direction.set(0.0F, -1.0F, 0.0F);
         distance = 0.0F;
      } else {
         out.direction.div(distance);
      }

      float raw = distance / 9.5F;
      out.raw = raw;
      out.stretch = softStretch(raw, minStretch, maxStretch);
      out.reached = raw <= maxStretch + 0.02F;
      return out;
   }

   public static float softStretch(float raw, float min, float max) {
      if (raw >= 1.0F) {
         float room = max - 1.0F;
         return room <= 1.0E-4F ? 1.0F : 1.0F + room * (float)Math.tanh((raw - 1.0F) / room);
      } else {
         float room = 1.0F - min;
         return room <= 1.0E-4F ? 1.0F : 1.0F - room * (float)Math.tanh((1.0F - raw) / room);
      }
   }

   public static Vector3f modelAngles(Quaternionf rotation, Vector3f dest) {
      float x = rotation.x;
      float y = rotation.y;
      float z = rotation.z;
      float w = rotation.w;
      float sinY = clamp(2.0F * (w * y - z * x), -1.0F, 1.0F);
      return dest.set(
         (float)Math.atan2(2.0F * (w * x + y * z), 1.0F - 2.0F * (x * x + y * y)),
         (float)Math.asin(sinY),
         (float)Math.atan2(2.0F * (w * z + x * y), 1.0F - 2.0F * (y * y + z * z))
      );
   }

   public static Quaternionf modelRotation(float xRot, float yRot, float zRot, Quaternionf dest) {
      return dest.rotationZYX(zRot, yRot, xRot);
   }

   public static Quaternionf armRotation(Vector3fc direction, Quaternionf dest) {
      return dest.rotationTo(DOWN.x(), DOWN.y(), DOWN.z(), direction.x(), -direction.y(), -direction.z());
   }

   public static Vector3f armDirection(float xRot, float yRot, float zRot, Vector3f dest) {
      modelRotation(xRot, yRot, zRot, new Quaternionf()).transform(dest.set(DOWN));
      return dest.set(dest.x, -dest.y, -dest.z);
   }

   public static Vector3f poseArm(Vector3fc degrees, int side, Vector3f dest) {
      return dest.set((float)(-Math.toRadians(degrees.x())), (float)(-side * Math.toRadians(degrees.z())), (float)(-side * Math.toRadians(degrees.y())));
   }

   public static boolean clearArm(
      Quaternionf arm, Vector3fc pivot, int side, float length, Quaternionf torso, Vector3fc torsoAt, Quaternionf head, Vector3fc headAt
   ) {
      Quaternionf torsoBack = new Quaternionf(torso).conjugate();
      Quaternionf headBack = new Quaternionf(head).conjugate();
      Vector3f deepestPoint = new Vector3f();
      Vector3f deepestOut = new Vector3f();
      Vector3f axis = new Vector3f();
      Quaternionf step = new Quaternionf();
      Quaternionf before = new Quaternionf();
      Quaternionf trial = new Quaternionf();
      boolean moved = false;

      for (int turn = 0; turn < 40; turn++) {
         if (depth(arm, pivot, side, length, torso, torsoAt, torsoBack, head, headAt, headBack, deepestPoint, deepestOut) <= 0.0F) {
            if (moved) {
               float in = 0.0F;
               float out = CLEAR_STEP;

               for (int i = 0; i < 5; i++) {
                  float middle = (in + out) * 0.5F;
                  trial.set(before).premul(step.fromAxisAngleRad(axis, middle));
                  if (depth(trial, pivot, side, length, torso, torsoAt, torsoBack, head, headAt, headBack, deepestPoint, deepestOut) > 0.0F) {
                     in = middle;
                  } else {
                     out = middle;
                  }
               }

               arm.set(before).premul(step.fromAxisAngleRad(axis, out));
            }

            return moved;
         }

         deepestPoint.sub(pivot).cross(deepestOut, axis);
         if (axis.lengthSquared() < 1.0E-8F) {
            arm.transform(axis.set(0.0F, 1.0F, 0.0F)).cross(side, 0.0F, 0.0F);
            if (axis.lengthSquared() < 1.0E-8F) {
               return moved;
            }
         }

         axis.normalize();
         before.set(arm);
         arm.premul(step.fromAxisAngleRad(axis, CLEAR_STEP));
         moved = true;
      }

      return moved;
   }

   private static float depth(
      Quaternionf arm,
      Vector3fc pivot,
      int side,
      float length,
      Quaternionf torso,
      Vector3fc torsoAt,
      Quaternionf torsoBack,
      Quaternionf head,
      Vector3fc headAt,
      Quaternionf headBack,
      Vector3f deepestPoint,
      Vector3f deepestOut
   ) {
      Vector3f point = new Vector3f();
      Vector3f local = new Vector3f();
      Vector3f out = new Vector3f();
      float deepest = 0.0F;

      for (int i = 0; i < 5; i++) {
         float along = 4.0F + (length - 4.0F) * i / 4.0F;
         arm.transform(point.set(side * 1.0F, along, 0.0F)).add(pivot);
         float depth = exit(torsoBack.transform(local.set(point).sub(torsoAt)), TORSO_BOX, side, false, out);
         if (depth > deepest) {
            deepest = depth;
            deepestPoint.set(point);
            torso.transform(deepestOut.set(out));
         }

         depth = exit(headBack.transform(local.set(point).sub(headAt)), HEAD_BOX, side, true, out);
         if (depth > deepest) {
            deepest = depth;
            deepestPoint.set(point);
            head.transform(deepestOut.set(out));
         }
      }

      return deepest;
   }

   private static float exit(Vector3fc local, float[] box, int side, boolean up, Vector3f way) {
      float minX = box[0] - 1.5F;
      float minY = box[1] - 1.5F;
      float minZ = box[2] - 1.5F;
      float maxX = box[3] + 1.5F;
      float maxY = box[4] + 1.5F;
      float maxZ = box[5] + 1.5F;
      if (!(local.x() <= minX) && !(local.x() >= maxX) && !(local.y() <= minY) && !(local.y() >= maxY) && !(local.z() <= minZ) && !(local.z() >= maxZ)) {
         float out = side > 0 ? maxX - local.x() : local.x() - minX;
         float forward = local.z() - minZ;
         float back = maxZ - local.z();
         float over = up ? local.y() - minY : Float.MAX_VALUE;
         float best = Math.min(Math.min(out, forward), Math.min(back, over));
         float z = share(back, best) - share(forward, best);
         way.set(side * share(out, best), -share(over, best), z);
         if (way.lengthSquared() < 1.0E-6F) {
            way.set(side, 0.0F, 0.0F);
         }

         way.normalize();
         return Math.max(best, 1.0E-4F);
      } else {
         return 0.0F;
      }
   }

   private static float share(float distance, float best) {
      return Math.max(0.0F, 1.0F - (distance - best) / 0.75F);
   }

   public static Vector3f toModel(Vector3fc body, Vector3f dest) {
      return dest.set(body.x(), 24.0F - body.y(), -body.z());
   }

   public static float[] lookAt(Vector3fc eyes, Vector3fc point, float maxYaw, float maxPitch) {
      float dx = point.x() - eyes.x();
      float dy = point.y() - eyes.y();
      float dz = point.z() - eyes.z();
      float flat = (float)Math.sqrt(dx * dx + dz * dz);
      float yaw = flat < 0.001F ? 0.0F : (float)Math.atan2(-dx, dz);
      float pitch = (float)Math.atan2(-dy, Math.max(flat, 0.001F));
      return new float[]{clamp(yaw, -maxYaw, maxYaw), clamp(pitch, -maxPitch, maxPitch)};
   }

   public static float smoothstep(float from, float to, float value) {
      float t = clamp((value - from) / (to - from), 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   public static float clamp(float value, float min, float max) {
      return value < min ? min : Math.min(value, max);
   }

   public static float walkSeconds(float length, float speed) {
      float gentle = 2.0F * (float)Math.sqrt(Math.max(length, 0.0F) / 4.0F);
      return Math.max(0.45F, Math.max(gentle, 1.875F * length / Math.max(speed, 0.1F)));
   }

   public static float walkEase(float t) {
      float c = clamp(t, 0.0F, 1.0F);
      return c * c * c * (c * (c * 6.0F - 15.0F) + 10.0F);
   }

   public static float strokeEnvelope(float t) {
      return !(t <= 0.0F) && !(t >= 1.0F) ? smoothstep(0.0F, 0.42F, t) * (1.0F - smoothstep(0.5F, 1.0F, t)) : 0.0F;
   }

   public static boolean inReach(float height, float shoulder, float maxStretch, float maxRise) {
      float arm = 9.5F * maxStretch;
      return height <= shoulder + maxRise + arm * 0.5F && height >= Math.min(shoulder - arm - 8.0F, -2.0F);
   }

   @FunctionalInterface
   public interface Obstacle {
      float inside(Vector3fc var1, Vector3fc var2);
   }

   public static final class Reach {
      public float lean;
      public float twist;
      public float rise;
      public final Vector3f shoulder = new Vector3f();
      public final Vector3f direction = new Vector3f();
      public float stretch = 1.0F;
      public float raw = 1.0F;
      public boolean reached;
   }

   public static final class Soft {
      private float value;
      private float velocity;
      private boolean set;

      public void snap(float to) {
         this.value = to;
         this.velocity = 0.0F;
         this.set = true;
      }

      public boolean isSet() {
         return this.set;
      }

      public float value() {
         return this.value;
      }

      public float update(float goal, float dt, float frequency) {
         if (!this.set) {
            this.snap(goal);
            return this.value;
         } else {
            float omega = (float) (Math.PI * 2) * frequency;
            float from = this.value - goal;
            float decay = (float)Math.exp(-omega * dt);
            float drift = (this.velocity + omega * from) * dt;
            this.value = goal + (from + drift) * decay;
            this.velocity = (this.velocity - omega * drift) * decay;
            return this.value;
         }
      }

      public float updateDegrees(float goal, float dt, float frequency) {
         if (!this.set) {
            this.snap(goal);
            return this.value;
         }

         float turn = (goal - this.value) % 360.0F;
         if (turn >= 180.0F) {
            turn -= 360.0F;
         } else if (turn < -180.0F) {
            turn += 360.0F;
         }

         return this.update(this.value + turn, dt, frequency);
      }
   }

   public static final class Standing {
      private float height;
      private float lowerFor;

      public float reach(float need, boolean busy, float dt) {
         if (need < 2.6F) {
            need = 0.0F;
         }

         if (need >= this.height) {
            this.height = need;
            this.lowerFor = 0.0F;
         } else if (busy) {
            this.lowerFor = 0.0F;
         } else {
            this.lowerFor += dt;
            if (this.lowerFor > 1.5F) {
               this.height = need;
               this.lowerFor = 0.0F;
            }
         }

         return this.height;
      }

      public float height() {
         return this.height;
      }

      public void reset() {
         this.height = 0.0F;
         this.lowerFor = 0.0F;
      }
   }
}
