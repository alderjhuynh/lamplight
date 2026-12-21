package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class PlacedContacts {
   public static final int MOST = 4;
   private static final float KEEP_SHARE = 0.05F;
   private static final float KEEP_HAIR = 0.005F;
   private static final float EDGE_HAIR = 0.01F;
   private static final float EDGE_SHARE = 0.05F;
   private final Vector3f between = new Vector3f();
   private final Vector3f axis = new Vector3f();
   private final Vector3f best = new Vector3f();
   private final Vector3f kept = new Vector3f();
   private final Vector3f faceRef = new Vector3f();
   private final Vector3f normalRef = new Vector3f();
   private final Vector3f faceInc = new Vector3f();
   private final Vector3f normalInc = new Vector3f();
   private final Vector3f edgeA = new Vector3f();
   private final Vector3f edgeB = new Vector3f();
   private final Vector3f rel = new Vector3f();
   private final Vector3f[] polygon = new Vector3f[16];
   private final Vector3f[] clipped = new Vector3f[16];
   private final Vector3f[] points = new Vector3f[16];
   private final float[] seps = new float[16];

   public PlacedContacts() {
      for (int i = 0; i < 16; i++) {
         this.polygon[i] = new Vector3f();
         this.clipped[i] = new Vector3f();
         this.points[i] = new Vector3f();
      }
   }

   private static float get(Vector3fc v, int i) {
      return i == 0 ? v.x() : (i == 1 ? v.y() : v.z());
   }

   private static float reach(Vector3fc[] axes, Vector3fc half, Vector3fc way) {
      return half.x() * Math.abs(axes[0].dot(way)) + half.y() * Math.abs(axes[1].dot(way)) + half.z() * Math.abs(axes[2].dot(way));
   }

   public boolean boxBox(
      Vector3fc centerA,
      Vector3fc[] axesA,
      Vector3fc halfA,
      Vector3fc centerB,
      Vector3fc[] axesB,
      Vector3fc halfB,
      float margin,
      int kept,
      PlacedContacts.Manifold out
   ) {
      this.between.set(centerA).sub(centerB);
      int bestAxis = -1;
      float bestScore = Float.MAX_VALUE;
      float keptScore = Float.NaN;
      float keptOverlap = 0.0F;

      for (int test = 0; test < 15; test++) {
         if (test < 3) {
            this.axis.set(axesA[test]);
         } else if (test < 6) {
            this.axis.set(axesB[test - 3]);
         } else {
            axesA[(test - 6) / 3].cross(axesB[(test - 6) % 3], this.axis);
            if (this.axis.lengthSquared() < 1.0E-6F) {
               continue;
            }

            this.axis.normalize();
         }

         float overlap = reach(axesA, halfA, this.axis) + reach(axesB, halfB, this.axis) - Math.abs(this.between.dot(this.axis));
         if (overlap < -margin) {
            return false;
         }

         float score = test < 6 ? overlap : overlap + 0.01F + 0.05F * Math.abs(overlap);
         if (test == kept) {
            keptScore = score;
            keptOverlap = overlap;
            this.kept.set(this.axis);
         }

         if (score < bestScore) {
            bestScore = score;
            bestAxis = test;
            this.best.set(this.axis);
         }
      }

      if (bestAxis < 0) {
         return false;
      }

      if (!Float.isNaN(keptScore) && keptScore <= bestScore + 0.05F * Math.abs(keptOverlap) + 0.005F) {
         bestAxis = kept;
         this.best.set(this.kept);
      }

      Vector3f normal = out.normal.set(this.best);
      if (normal.dot(this.between) < 0.0F) {
         normal.negate();
      }

      out.axis = bestAxis;
      out.count = 0;
      if (bestAxis < 3) {
         this.face(centerA, axesA, halfA, bestAxis, this.normalRef.set(normal).negate(), centerB, axesB, halfB, margin, true, out);
      } else if (bestAxis < 6) {
         this.face(centerB, axesB, halfB, bestAxis - 3, this.normalRef.set(normal), centerA, axesA, halfA, margin, false, out);
      } else {
         this.edges(centerA, axesA, halfA, (bestAxis - 6) / 3, centerB, axesB, halfB, (bestAxis - 6) % 3, margin, out);
      }

      return out.count > 0;
   }

   private void face(
      Vector3fc centerR,
      Vector3fc[] axesR,
      Vector3fc halfR,
      int side,
      Vector3f normal,
      Vector3fc centerI,
      Vector3fc[] axesI,
      Vector3fc halfI,
      float margin,
      boolean refIsA,
      PlacedContacts.Manifold out
   ) {
      this.faceRef.set(normal).mul(get(halfR, side)).add(centerR);
      int t1 = (side + 1) % 3;
      int t2 = (side + 2) % 3;
      int incident = 0;
      float most = -1.0F;

      for (int k = 0; k < 3; k++) {
         float along = Math.abs(axesI[k].dot(normal));
         if (along > most) {
            most = along;
            incident = k;
         }
      }

      float sign = axesI[incident].dot(normal) > 0.0F ? -1.0F : 1.0F;
      this.normalInc.set(axesI[incident]).mul(sign);
      this.faceInc.set(this.normalInc).mul(get(halfI, incident)).add(centerI);
      Vector3fc a1 = axesI[(incident + 1) % 3];
      Vector3fc a2 = axesI[(incident + 2) % 3];
      float f1 = get(halfI, (incident + 1) % 3);
      float f2 = get(halfI, (incident + 2) % 3);
      this.polygon[0].set(this.faceInc).fma(f1, a1).fma(f2, a2);
      this.polygon[1].set(this.faceInc).fma(-f1, a1).fma(f2, a2);
      this.polygon[2].set(this.faceInc).fma(-f1, a1).fma(-f2, a2);
      this.polygon[3].set(this.faceInc).fma(f1, a1).fma(-f2, a2);
      int count = 4;
      count = this.clip(count, axesR[t1], 1.0F, centerR, get(halfR, t1));
      count = this.clip(count, axesR[t1], -1.0F, centerR, get(halfR, t1));
      count = this.clip(count, axesR[t2], 1.0F, centerR, get(halfR, t2));
      count = this.clip(count, axesR[t2], -1.0F, centerR, get(halfR, t2));
      int kept = 0;

      for (int i = 0; i < count; i++) {
         float sep = this.rel.set(this.polygon[i]).sub(this.faceRef).dot(normal);
         if (sep <= margin) {
            this.points[kept].set(this.polygon[i]);
            this.seps[kept] = sep;
            kept++;
         }
      }

      this.reduce(kept, normal, out);

      for (int i = 0; i < out.count; i++) {
         Vector3f onInc = refIsA ? out.onB[i] : out.onA[i];
         Vector3f onRef = refIsA ? out.onA[i] : out.onB[i];
         onRef.set(onInc).fma(out.depth[i], normal);
      }
   }

   private int clip(int count, Vector3fc side, float sign, Vector3fc center, float reach) {
      if (count == 0) {
         return 0;
      }

      int made = 0;

      for (int i = 0; i < count; i++) {
         Vector3f p = this.polygon[i];
         Vector3f q = this.polygon[(i + 1) % count];
         float dp = sign * (side.x() * (p.x - center.x()) + side.y() * (p.y - center.y()) + side.z() * (p.z - center.z())) - reach;
         float dq = sign * (side.x() * (q.x - center.x()) + side.y() * (q.y - center.y()) + side.z() * (q.z - center.z())) - reach;
         if (dp <= 0.0F) {
            this.clipped[made++].set(p);
         }

         if (dp <= 0.0F != dq <= 0.0F && made < this.clipped.length) {
            float k = dp / (dp - dq);
            this.clipped[made++].set(q).sub(p).mul(k).add(p);
         }
      }

      for (int i = 0; i < made; i++) {
         this.polygon[i].set(this.clipped[i]);
      }

      return made;
   }

   private void reduce(int count, Vector3f normal, PlacedContacts.Manifold out) {
      out.count = 0;
      if (count > 4) {
         int first = 0;

         for (int i = 1; i < count; i++) {
            if (this.seps[i] < this.seps[first]) {
               first = i;
            }
         }

         int second = -1;
         float far = -1.0F;

         for (int i = 0; i < count; i++) {
            float d = this.points[i].distanceSquared(this.points[first]);
            if (i != first && d > far) {
               far = d;
               second = i;
            }
         }

         int third = -1;
         int fourth = -1;
         float high = 1.0E-6F;
         float low = -1.0E-6F;
         this.edgeA.set(this.points[second]).sub(this.points[first]);

         for (int i = 0; i < count; i++) {
            if (i != first && i != second) {
               float area = this.edgeA.cross(this.rel.set(this.points[i]).sub(this.points[first]), this.edgeB).dot(normal);
               if (area > high) {
                  high = area;
                  third = i;
               }

               if (area < low) {
                  low = area;
                  fourth = i;
               }
            }
         }

         this.add(out, first);
         this.add(out, second);
         if (third >= 0) {
            this.add(out, third);
         }

         if (fourth >= 0) {
            this.add(out, fourth);
         }
      } else {
         for (int i = 0; i < count; i++) {
            this.add(out, i);
         }
      }
   }

   private void add(PlacedContacts.Manifold out, int index) {
      out.onA[out.count].set(this.points[index]);
      out.onB[out.count].set(this.points[index]);
      out.depth[out.count] = -this.seps[index];
      out.count++;
   }

   private void edges(
      Vector3fc centerA,
      Vector3fc[] axesA,
      Vector3fc halfA,
      int i,
      Vector3fc centerB,
      Vector3fc[] axesB,
      Vector3fc halfB,
      int j,
      float margin,
      PlacedContacts.Manifold out
   ) {
      Vector3f normal = out.normal;
      this.edgeA.set(centerA);

      for (int k = 0; k < 3; k++) {
         if (k != i) {
            this.edgeA.fma(axesA[k].dot(normal) > 0.0F ? -get(halfA, k) : get(halfA, k), axesA[k]);
         }
      }

      this.edgeB.set(centerB);

      for (int k = 0; k < 3; k++) {
         if (k != j) {
            this.edgeB.fma(axesB[k].dot(normal) > 0.0F ? get(halfB, k) : -get(halfB, k), axesB[k]);
         }
      }

      Vector3fc dirA = axesA[i];
      Vector3fc dirB = axesB[j];
      this.rel.set(this.edgeA).sub(this.edgeB);
      float b = dirA.dot(dirB);
      float c = dirA.dot(this.rel);
      float f = dirB.dot(this.rel);
      float denominator = 1.0F - b * b;
      float s = denominator > 1.0E-6F ? clamp((b * f - c) / denominator, get(halfA, i)) : 0.0F;
      float t = clamp(b * s + f, get(halfB, j));
      s = clamp(b * t - c, get(halfA, i));
      out.onA[0].set(this.edgeA).fma(s, dirA);
      out.onB[0].set(this.edgeB).fma(t, dirB);
      float depth = this.rel.set(out.onB[0]).sub(out.onA[0]).dot(normal);
      if (depth < -margin) {
         out.count = 0;
      } else {
         out.depth[0] = depth;
         out.count = 1;
      }
   }

   private static float clamp(float value, float half) {
      return Math.max(-half, Math.min(half, value));
   }

   public static final class Manifold {
      public int count;
      public int axis;
      public final Vector3f normal = new Vector3f();
      public final Vector3f[] onA = new Vector3f[4];
      public final Vector3f[] onB = new Vector3f[4];
      public final float[] depth = new float[4];

      public Manifold() {
         for (int i = 0; i < 4; i++) {
            this.onA[i] = new Vector3f();
            this.onB[i] = new Vector3f();
         }
      }
   }
}
