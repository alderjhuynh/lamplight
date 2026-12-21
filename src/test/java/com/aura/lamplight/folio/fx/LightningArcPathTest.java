package com.aura.lamplight.folio.fx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public final class LightningArcPathTest {
	private static final double[] FROM = {0.0, 64.0, 0.0};
	private static final double[] TO = {6.0, 65.0, 3.0};

	@Test
	void mainStrandKeepsItsEndpoints() {
		LightningArcPath.Strand main = LightningArcPath.generate(7L, 0, FROM, TO).main();
		double[][] p = main.points();
		assertArrayEquals(FROM, p[0], 1.0E-9);
		assertArrayEquals(TO, p[p.length - 1], 1.0E-9);
		assertEquals(0.0, main.s()[0], 0.0);
		assertEquals(1.0, main.s()[p.length - 1], 0.0);
	}

	@Test
	void sameSeedAndFrameIsDeterministic() {
		LightningArcPath.Arc a = LightningArcPath.generate(42L, 3, FROM, TO);
		LightningArcPath.Arc b = LightningArcPath.generate(42L, 3, FROM, TO);
		assertArrayEquals(a.main().points()[5], b.main().points()[5], 0.0);
		assertEquals(a.branches().size(), b.branches().size());
	}

	@Test
	void frameRerollsDetailButKeepsCoarseShape() {
		double[][] f0 = LightningArcPath.generate(42L, 0, FROM, TO).main().points();
		double[][] f1 = LightningArcPath.generate(42L, 1, FROM, TO).main().points();
		assertEquals(f0.length, f1.length);
		int n = f0.length - 1;
		int coarseStep = n >> LightningArcPath.STABLE_LEVELS;
		for (int i = 0; i <= n; i += coarseStep) {
			assertArrayEquals(f0[i], f1[i], 1.0E-9, "coarse vertex " + i + " should not change between frames");
		}
		boolean anyDifferent = false;
		for (int i = 1; i < n; i++) {
			if (i % coarseStep != 0 && distance(f0[i], f1[i]) > 1.0E-6) {
				anyDifferent = true;
			}
		}
		assertTrue(anyDifferent, "fine detail should re-roll");
	}

	@Test
	void forksStartOnTheMainStrandAndEndShortOfTheTarget() {
		LightningArcPath.Arc arc = LightningArcPath.generate(99L, 0, FROM, TO);
		assertFalse(arc.branches().isEmpty());
		double length = distance(FROM, TO);
		for (LightningArcPath.Strand fork : arc.branches()) {
			assertTrue(fork.branch());
			double[] root = fork.points()[0];
			boolean onMain = false;
			for (double[] m : arc.main().points()) {
				onMain |= distance(m, root) < 1.0E-9;
			}
			assertTrue(onMain, "fork root should sit on a main vertex");
			double reach = distance(root, fork.points()[fork.points().length - 1]);
			assertTrue(reach < length * 0.6, "fork too long: " + reach);
		}
	}

	@Test
	void lateralWanderIsBounded() {
		for (long seed = 0; seed < 50; seed++) {
			double[][] p = LightningArcPath.generate(seed, (int) seed, FROM, TO).main().points();
			for (double[] point : p) {
				assertTrue(distanceToSegment(point, FROM, TO) < 2.5, "seed " + seed + " wandered too far");
			}
		}
	}

	@Test
	void degenerateArcDoesNotThrow() {
		LightningArcPath.Arc arc = LightningArcPath.generate(1L, 0, FROM, FROM.clone());
		assertEquals(2, arc.main().points().length);
		assertTrue(arc.branches().isEmpty());
	}

	@Test
	void verticalArcsAreHandled() {
		double[][] p = LightningArcPath.generate(5L, 0, new double[] {0, 0, 0}, new double[] {0, 12, 0}).main().points();
		for (double[] point : p) {
			assertFalse(Double.isNaN(point[0] + point[1] + point[2]));
		}
	}

	private static double distance(final double[] a, final double[] b) {
		double dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private static double distanceToSegment(final double[] p, final double[] a, final double[] b) {
		double[] ab = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
		double[] ap = {p[0] - a[0], p[1] - a[1], p[2] - a[2]};
		double t = Math.max(0.0, Math.min(1.0, (ab[0] * ap[0] + ab[1] * ap[1] + ab[2] * ap[2]) / (ab[0] * ab[0] + ab[1] * ab[1] + ab[2] * ab[2])));
		return distance(p, new double[] {a[0] + ab[0] * t, a[1] + ab[1] * t, a[2] + ab[2] * t});
	}
}
