package com.aura.lamplight.ambrosia.stations.impl.client.anim;

import com.aura.lamplight.ambrosia.stations.impl.Clamp;

public final class Easing {
   private static final float FLIGHT_X1 = 0.25F;
   private static final float FLIGHT_Y1 = 0.1F;
   private static final float FLIGHT_X2 = 0.25F;
   private static final float FLIGHT_Y2 = 1.0F;

   private Easing() {
   }

   public static float inOutCubic(float t) {
      t = Clamp.clamp(t, 0.0F, 1.0F);
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   public static float outCubic(float t) {
      t = Clamp.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   public static float flight(float t) {
      t = Clamp.clamp(t, 0.0F, 1.0F);
      return bezier(bezierParameter(t, 0.25F, 0.25F), 0.1F, 1.0F);
   }

   public static float flightInverse(float value) {
      value = Clamp.clamp(value, 0.0F, 1.0F);
      return bezier(bezierParameter(value, 0.1F, 1.0F), 0.25F, 0.25F);
   }

   private static float bezier(float s, float p1, float p2) {
      float inv = 1.0F - s;
      return 3.0F * inv * inv * s * p1 + 3.0F * inv * s * s * p2 + s * s * s;
   }

   private static float bezierParameter(float value, float p1, float p2) {
      float low = 0.0F;
      float high = 1.0F;

      for (int i = 0; i < 24; i++) {
         float mid = (low + high) * 0.5F;
         if (bezier(mid, p1, p2) < value) {
            low = mid;
         } else {
            high = mid;
         }
      }

      return (low + high) * 0.5F;
   }

   public static float approach(float current, float target, float halfLife, float dt) {
      if (halfLife <= 0.0F) {
         return target;
      }

      float k = (float)Math.pow(0.5, dt / halfLife);
      return target + (current - target) * k;
   }
}
