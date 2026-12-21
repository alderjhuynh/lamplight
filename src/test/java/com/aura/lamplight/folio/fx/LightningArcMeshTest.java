package com.aura.lamplight.folio.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public final class LightningArcMeshTest {
	private static final double[] CAMERA = {-4.0, 66.0, -6.0};
	private static final LightningArcPath.Arc ARC =
		LightningArcPath.generate(11L, 0, new double[] {0, 64, 0}, new double[] {7, 65, 2});

	@Test
	void emitsWholeQuads() {
		float[] v = LightningArcMesh.build(ARC, 0.15, 1.0, CAMERA, 0.3F, 0.1F);
		assertTrue(v.length > 0);
		assertEquals(0, v.length % (LightningArcMesh.STRIDE * 4));
	}

	@Test
	void everyFloatIsFiniteAndDataChannelsStayInRange() {
		for (double scale : new double[] {1.0, LightningArcMesh.GLOW_SCALE}) {
			float[] v = LightningArcMesh.build(ARC, 0.15, scale, CAMERA, 0.3F, 0.6F);
			for (int i = 0; i < v.length; i += LightningArcMesh.STRIDE) {
				for (int k = 0; k < LightningArcMesh.STRIDE; k++) {
					assertTrue(Float.isFinite(v[i + k]));
				}
				assertTrue(Math.abs(v[i + 4]) == 1.0F, "v must be +-1");
				assertTrue(v[i + 5] == 0.3F && v[i + 6] == 0.6F, "seed/life pass through");
				assertTrue(v[i + 7] >= 0.0F && v[i + 7] <= 1.0F, "s in 0..1");
				assertTrue(v[i + 8] == LightningArcMesh.KIND_MAIN || v[i + 8] == LightningArcMesh.KIND_FORK);
			}
		}
	}

	@Test
	void ribbonFacesTheCamera() {
		float[] v = LightningArcMesh.build(ARC, 0.15, 1.0, CAMERA, 0.0F, 0.0F);
		int stride = LightningArcMesh.STRIDE;
		for (int quad = 0; quad < 6; quad++) {
			int o = quad * stride * 4;
			double[] across = {v[o] - v[o + stride], v[o + 1] - v[o + stride + 1], v[o + 2] - v[o + stride + 2]};
			double[] mid = {(v[o] + v[o + stride]) * 0.5, (v[o + 1] + v[o + stride + 1]) * 0.5, (v[o + 2] + v[o + stride + 2]) * 0.5};
			double dot = across[0] * mid[0] + across[1] * mid[1] + across[2] * mid[2];
			double lens = Math.sqrt(across[0] * across[0] + across[1] * across[1] + across[2] * across[2])
				* Math.sqrt(mid[0] * mid[0] + mid[1] * mid[1] + mid[2] * mid[2]);
			assertTrue(Math.abs(dot / lens) < 0.35, "ribbon width direction should be roughly perpendicular to the view ray");
		}
	}

	@Test
	void haloHasNoForksAndFollowsASmoothedLine() {
		float[] body = LightningArcMesh.build(ARC, 0.15, 1.0, CAMERA, 0.0F, 0.0F);
		float[] halo = LightningArcMesh.build(ARC, 0.15, LightningArcMesh.GLOW_SCALE, CAMERA, 0.0F, 0.0F);
		int quadFloats = LightningArcMesh.STRIDE * 4;
		int mainQuads = ARC.main().points().length - 1;
		int forkQuads = 0;
		for (LightningArcPath.Strand fork : ARC.branches()) {
			forkQuads += fork.points().length - 1;
		}
		assertEquals((mainQuads + forkQuads) * quadFloats, body.length);
		int envelopePoints = LightningArcMesh.envelope(ARC.main()).points().length;
		assertTrue(envelopePoints >= 4 && envelopePoints <= 12, "envelope should be a handful of points");
		assertEquals((4 * (envelopePoints - 1) + 3) * quadFloats, halo.length);
		// forks come first, so every fork vertex is flagged before the first main vertex
		int firstMain = forkQuads * quadFloats;
		assertTrue(body[LightningArcMesh.STRIDE - 1] == LightningArcMesh.KIND_FORK);
		assertTrue(body[firstMain + LightningArcMesh.STRIDE - 1] == LightningArcMesh.KIND_MAIN);
	}

	@Test
	void haloIsWiderThanBody() {
		float[] body = LightningArcMesh.build(ARC, 0.15, 1.0, CAMERA, 0.0F, 0.0F);
		float[] halo = LightningArcMesh.build(ARC, 0.15, LightningArcMesh.GLOW_SCALE, CAMERA, 0.0F, 0.0F);
		int quadFloats = LightningArcMesh.STRIDE * 4;
		int forkQuads = 0;
		for (LightningArcPath.Strand fork : ARC.branches()) {
			forkQuads += fork.points().length - 1;
		}
		double bodyAvg = averageWidth(body, forkQuads * quadFloats);
		double haloAvg = averageWidth(halo, 0);
		assertTrue(haloAvg > bodyAvg * 1.5, "halo " + haloAvg + " vs body " + bodyAvg);
	}

	private static double averageWidth(final float[] v, final int from) {
		int quadFloats = LightningArcMesh.STRIDE * 4;
		double sum = 0.0;
		int count = 0;
		for (int o = from; o < v.length; o += quadFloats) {
			sum += width(v, o);
			count++;
		}
		return sum / count;
	}

	private static double width(final float[] v, final int o) {
		int stride = LightningArcMesh.STRIDE;
		double dx = v[o] - v[o + stride], dy = v[o + 1] - v[o + stride + 1], dz = v[o + 2] - v[o + stride + 2];
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
