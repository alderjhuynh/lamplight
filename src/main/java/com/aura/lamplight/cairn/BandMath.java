package com.aura.lamplight.cairn;

public final class BandMath {
	public static final int BANDS = 5;
	public static final int MIN_BAND = 1;
	public static final int MAX_BAND = 5;
	public static final int BUBBLE_REDUCTION = 1;
	public static final double VANILLA_ARC_COMPENSATION = 0.2;

	private BandMath() {
	}

	public static int clampBand(int band) {
		return Math.max(MIN_BAND, Math.min(MAX_BAND, band));
	}

	public static int index(int band) {
		return clampBand(band) - 1;
	}

	public static int ringBand(double distance, double[] edges) {
		int band = MIN_BAND;
		for (double edge : edges) {
			if (distance >= edge) {
				band++;
			} else {
				break;
			}
		}
		return clampBand(band);
	}

	public static int applyBubble(int band, boolean inBubble) {
		return inBubble ? Math.max(MIN_BAND, band - BUBBLE_REDUCTION) : band;
	}

	public static int applyModifiers(int band, int hits, int cap) {
		int bonus = Math.min(Math.max(hits, 0), Math.max(cap, 0));
		return clampBand(band + bonus);
	}

	public static int finalBand(double distance, double[] edges, boolean inBubble, int modifierHits, int modifierCap) {
		int band = ringBand(distance, edges);
		band = applyBubble(band, inBubble);
		return applyModifiers(band, modifierHits, modifierCap);
	}

	public static float tellPitch(float pitch, int band, double dropPerBand, double floor) {
		int above = clampBand(band) - MIN_BAND;
		if (above == 0 || pitch <= floor) {
			return pitch;
		}
		return (float) Math.max(floor, pitch - dropPerBand * above);
	}

	public static float tellVolume(float volume, int band, double risePerBand, double cap) {
		int above = clampBand(band) - MIN_BAND;
		if (above == 0 || volume >= cap) {
			return volume;
		}
		return (float) Math.min(cap, volume + risePerBand * above);
	}

	public static int scaleXp(int base, double multiplier, double roll) {
		if (base <= 0) {
			return base;
		}
		double scaled = base * multiplier;
		int whole = (int) Math.floor(scaled);
		return roll < scaled - whole ? whole + 1 : whole;
	}

	public static double[] leadAim(double dx, double dz, double vx, double vz, double arrowSpeed, double factor) {
		if (factor <= 0.0 || arrowSpeed <= 0.0 || (vx == 0.0 && vz == 0.0)) {
			return new double[] {dx, dz};
		}
		double t = Math.sqrt(dx * dx + dz * dz) / arrowSpeed;
		for (int i = 0; i < 3; i++) {
			t = Math.sqrt((dx + vx * t) * (dx + vx * t) + (dz + vz * t) * (dz + vz * t)) / arrowSpeed;
		}
		return new double[] {dx + vx * t * factor, dz + vz * t * factor};
	}
}
