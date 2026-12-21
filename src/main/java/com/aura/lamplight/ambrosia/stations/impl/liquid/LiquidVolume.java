package com.aura.lamplight.ambrosia.stations.impl.liquid;

public final class LiquidVolume {
   private static final float UPRIGHT = 1.0E-4F;
   private static final int STEPS = 26;

   private LiquidVolume() {
   }

   public static float level(float hx, float hy, float hz, float ux, float uy, float uz, float fraction) {
      float share = Math.max(0.0F, Math.min(1.0F, fraction));
      if (Math.abs(ux) < 1.0E-4F && Math.abs(uz) < 1.0E-4F) {
         return (2.0F * share - 1.0F) * hy * Math.signum(uy == 0.0F ? 1.0F : uy);
      }

      double floor = 0.001 * Math.max(hx, Math.max(hy, hz));
      double a = Math.max(2.0 * hx * Math.abs(ux), floor);
      double b = Math.max(2.0 * hy * Math.abs(uy), floor);
      double c = Math.max(2.0 * hz * Math.abs(uz), floor);
      double low = 0.0;
      double high = a + b + c;

      for (int i = 0; i < 26; i++) {
         double middle = (low + high) / 2.0;
         if (shareBelow(middle, a, b, c) < share) {
            low = middle;
         } else {
            high = middle;
         }
      }

      return (float)((low + high - a - b - c) / 2.0);
   }

   public static float shareBelow(float hx, float hy, float hz, float ux, float uy, float uz, float level) {
      double floor = 0.001 * Math.max(hx, Math.max(hy, hz));
      double a = Math.max(2.0 * hx * Math.abs(ux), floor);
      double b = Math.max(2.0 * hy * Math.abs(uy), floor);
      double c = Math.max(2.0 * hz * Math.abs(uz), floor);
      return (float)shareBelow(level + (a + b + c) / 2.0, a, b, c);
   }

   private static double shareBelow(double s, double a, double b, double c) {
      double sum = 0.0;

      for (int corner = 0; corner < 8; corner++) {
         double past = s - ((corner & 1) != 0 ? a : 0.0) - ((corner & 2) != 0 ? b : 0.0) - ((corner & 4) != 0 ? c : 0.0);
         if (past > 0.0) {
            double cube = past * past * past;
            sum += Integer.bitCount(corner) % 2 == 0 ? cube : -cube;
         }
      }

      return Math.max(0.0, Math.min(1.0, sum / (6.0 * a * b * c)));
   }
}
