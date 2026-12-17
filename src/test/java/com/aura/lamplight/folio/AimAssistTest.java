package com.aura.lamplight.folio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aura.lamplight.folio.spell.AimAssist;
import com.aura.lamplight.folio.spell.TargetProfile;
import org.junit.jupiter.api.Test;

public final class AimAssistTest {

    @Test
    void marginGrowsWithDistance() {
        assertEquals(AimAssist.BASE_MARGIN, AimAssist.margin(0.0D), 1.0E-9D);
        assertTrue(AimAssist.margin(10.0D) > AimAssist.margin(2.0D));
        assertTrue(AimAssist.margin(30.0D) > AimAssist.margin(10.0D));
    }

    @Test
    void marginIsCapped() {
        assertEquals(AimAssist.MAX_MARGIN, AimAssist.margin(500.0D), 1.0E-9D);
        assertEquals(AimAssist.MAX_MARGIN, AimAssist.margin(Double.MAX_VALUE), 1.0E-9D);
    }

    @Test
    void negativeDistanceIsTreatedAsZero() {
        assertEquals(AimAssist.BASE_MARGIN, AimAssist.margin(-5.0D), 1.0E-9D);
    }

    @Test
    void rayDistanceIsPerpendicularForAPointBesideTheRay() {
        double d = AimAssist.distanceToRay(0, 0, 0, 1, 0, 0, 10, 4, 2, 0);
        assertEquals(2.0D, d, 1.0E-9D);
    }

    @Test
    void rayDistanceIsZeroForAPointOnTheRay() {
        assertEquals(0.0D, AimAssist.distanceToRay(0, 0, 0, 0, 0, 1, 10, 0, 0, 7), 1.0E-9D);
    }

    @Test
    void pointsBehindOrPastTheRayMeasureToItsEndpoints() {
        assertEquals(3.0D, AimAssist.distanceToRay(0, 0, 0, 1, 0, 0, 10, -3, 0, 0), 1.0E-9D);
        assertEquals(5.0D, AimAssist.distanceToRay(0, 0, 0, 1, 0, 0, 10, 15, 0, 0), 1.0E-9D);
    }

    @Test
    void crosshairBeatsDistanceWhenRankingAssistedTargets() {
        double near = AimAssist.distanceToRay(0, 0, 0, 1, 0, 0, 30, 5, 0.55, 0);
        double far = AimAssist.distanceToRay(0, 0, 0, 1, 0, 0, 30, 25, 0.1, 0);
        assertTrue(far < near);
    }

    @Test
    void coneIsOnlyEnabledWhenBothLimitsArePositive() {
        assertTrue(!TargetProfile.harm(20.0D).hasCone());
        assertTrue(TargetProfile.harm(20.0D).withCone(0.9D, 12.0D).hasCone());
        assertTrue(!TargetProfile.harm(20.0D).withCone(0.0D, 12.0D).hasCone());
        assertEquals(TargetProfile.Mode.HELP, TargetProfile.help(8.0D).mode());
    }
}
