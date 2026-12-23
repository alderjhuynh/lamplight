package com.aura.lamplight.picturesque.tpcam;

public final class TpcamLimits {
   public static final double MAX_RAY_ORIGIN_OFFSET = 6.5;
   public static final double MAX_REACH_ORIGIN_OFFSET = 1.5;
   public static final double HIT_BUFFER = 1.0;

   private TpcamLimits() {
   }

   public static boolean isFinite(double x, double y, double z) {
      return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
   }

   public static double clampScale(double length, double max) {
      return length > max ? max / length : 1.0;
   }

   public static boolean isRayAcceptable(double originDistance, double rayLength, double blockRange) {
      return originDistance <= MAX_RAY_ORIGIN_OFFSET && rayLength <= blockRange + MAX_RAY_ORIGIN_OFFSET + HIT_BUFFER;
   }

   public static boolean isHitAcceptable(double hitDistance, double blockRange) {
      return hitDistance <= blockRange + HIT_BUFFER;
   }
}
