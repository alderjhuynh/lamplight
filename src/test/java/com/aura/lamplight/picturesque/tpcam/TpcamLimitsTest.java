package com.aura.lamplight.picturesque.tpcam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TpcamLimitsTest {
   @Test
   void rejectsNonFiniteVectors() {
      assertTrue(TpcamLimits.isFinite(1.0, -2.0, 0.0));
      assertFalse(TpcamLimits.isFinite(Double.NaN, 0.0, 0.0));
      assertFalse(TpcamLimits.isFinite(0.0, Double.POSITIVE_INFINITY, 0.0));
   }

   @Test
   void clampsOnlyLongOffsets() {
      assertEquals(1.0, TpcamLimits.clampScale(0.0, 1.5));
      assertEquals(1.0, TpcamLimits.clampScale(0.75, 1.5));
      assertEquals(1.5, 100.0 * TpcamLimits.clampScale(100.0, 1.5), 1.0E-9);
   }

   @Test
   void acceptsEveryLimitedCameraOffset() {
      double furthest = Math.sqrt(3.0 * 3.0 + 1.5 * 1.5 + 5.0 * 5.0);
      assertTrue(TpcamLimits.isRayAcceptable(furthest, 4.5 + furthest, 4.5));
   }

   @Test
   void rejectsFarOriginsLongRaysAndFarHits() {
      assertFalse(TpcamLimits.isRayAcceptable(20.0, 4.5, 4.5));
      assertFalse(TpcamLimits.isRayAcceptable(1.0, 100.0, 4.5));
      assertTrue(TpcamLimits.isHitAcceptable(5.5, 4.5));
      assertFalse(TpcamLimits.isHitAcceptable(5.6, 4.5));
   }
}
