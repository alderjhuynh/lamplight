package com.aura.lamplight.cairn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public final class BandMathTest {
	private static final double[] EDGES = {300.0, 800.0, 1600.0, 2800.0};

	@Test
	void ringsAreHardBorders() {
		assertEquals(1, BandMath.ringBand(0, EDGES));
		assertEquals(1, BandMath.ringBand(299.99, EDGES));
		assertEquals(2, BandMath.ringBand(300.0, EDGES));
		assertEquals(2, BandMath.ringBand(799.99, EDGES));
		assertEquals(3, BandMath.ringBand(800.0, EDGES));
		assertEquals(4, BandMath.ringBand(1600.0, EDGES));
		assertEquals(5, BandMath.ringBand(2800.0, EDGES));
		assertEquals(5, BandMath.ringBand(1_000_000.0, EDGES));
	}

	@Test
	void ringsAreFlatInsideABand() {
		assertEquals(BandMath.ringBand(1000, EDGES), BandMath.ringBand(1010, EDGES));
	}

	@Test
	void bubbleIsAFlatMinusOneWithFloorOne() {
		assertEquals(1, BandMath.applyBubble(1, true));
		assertEquals(1, BandMath.applyBubble(2, true));
		assertEquals(4, BandMath.applyBubble(5, true));
		assertEquals(5, BandMath.applyBubble(5, false));
	}

	@Test
	void modifiersAreCappedAndFinalBandCapsAtFive() {
		assertEquals(3, BandMath.applyModifiers(2, 1, 1));
		assertEquals(3, BandMath.applyModifiers(2, 2, 1));
		assertEquals(4, BandMath.applyModifiers(2, 2, 2));
		assertEquals(5, BandMath.applyModifiers(5, 2, 1));
		assertEquals(2, BandMath.applyModifiers(2, 0, 1));
	}

	@Test
	void bubbleThenModifiersOrder() {
		assertEquals(2, BandMath.finalBand(10, EDGES, true, 1, 1));
		assertEquals(3, BandMath.finalBand(900, EDGES, true, 2, 1));
	}

	@Test
	void soundTellMatchesSpec() {
		assertEquals(1.0f, BandMath.tellPitch(1.0f, 1, 0.04, 0.6), 1e-6);
		assertEquals(0.84f, BandMath.tellPitch(1.0f, 5, 0.04, 0.6), 1e-6);
		assertEquals(0.6f, BandMath.tellPitch(0.7f, 5, 0.04, 0.6), 1e-6);
		assertEquals(0.5f, BandMath.tellPitch(0.5f, 5, 0.04, 0.6), 1e-6);
		assertEquals(1.0f, BandMath.tellVolume(1.0f, 1, 0.05, 1.3), 1e-6);
		assertEquals(1.2f, BandMath.tellVolume(1.0f, 5, 0.05, 1.3), 1e-6);
		assertEquals(1.3f, BandMath.tellVolume(1.2f, 5, 0.05, 1.3), 1e-6);
		assertEquals(1.6f, BandMath.tellVolume(1.6f, 5, 0.05, 1.3), 1e-6);
	}

	@Test
	void xpRoundingPreservesTheMean() {
		assertEquals(5, BandMath.scaleXp(5, 1.0, 0.99));
		assertEquals(6, BandMath.scaleXp(5, 1.25, 0.5));
		assertEquals(7, BandMath.scaleXp(5, 1.25, 0.2));
		double sum = 0;
		int n = 10_000;
		for (int i = 0; i < n; i++) {
			sum += BandMath.scaleXp(5, 1.25, (i + 0.5) / n);
		}
		assertEquals(6.25, sum / n, 0.01);
	}

	@Test
	void skeletonLeadAimsAheadOfAMovingTarget() {
		double[] still = BandMath.leadAim(20, 0, 0, 0, 1.5, 1.0);
		assertEquals(20, still[0], 1e-9);
		double[] moving = BandMath.leadAim(20, 0, 0, 0.2, 1.5, 1.0);
		assertEquals(20, moving[0], 1e-9);
		assertTrue(moving[1] > 2.0, "should lead in +z");
		double[] half = BandMath.leadAim(20, 0, 0, 0.2, 1.5, 0.5);
		assertEquals(moving[1] / 2, half[1], 1e-9);
		double[] off = BandMath.leadAim(20, 0, 0, 0.2, 1.5, 0.0);
		assertEquals(0, off[1], 1e-9);
	}
}
