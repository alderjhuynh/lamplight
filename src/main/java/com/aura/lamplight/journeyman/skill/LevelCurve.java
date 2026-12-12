package com.aura.lamplight.journeyman.skill;

import com.aura.lamplight.journeyman.JourneymanConfig;

public final class LevelCurve {
	private final double[] cumulative;

	public LevelCurve(final int maxLevel, final double flat, final double linear, final double powerScale, final double power) {
		this.cumulative = new double[maxLevel + 1];
		for (int level = 1; level <= maxLevel; level++) {
			cumulative[level] = cumulative[level - 1] + cost(level - 1, flat, linear, powerScale, power);
		}
	}

	public static LevelCurve from(final JourneymanConfig c) {
		return new LevelCurve(c.maxLevel, c.curveFlat, c.curveLinear, c.curvePowerScale, c.curvePower);
	}

	public static double cost(final int level, final double flat, final double linear, final double powerScale, final double power) {
		return flat + linear * level + powerScale * Math.pow(level, power);
	}

	public int maxLevel() {
		return cumulative.length - 1;
	}

	public double xpForLevel(final int level) {
		return cumulative[Math.max(0, Math.min(maxLevel(), level))];
	}

	public int levelFor(final double totalXp) {
		int lo = 0;
		int hi = maxLevel();
		while (lo < hi) {
			int mid = (lo + hi + 1) >>> 1;
			if (cumulative[mid] <= totalXp) {
				lo = mid;
			} else {
				hi = mid - 1;
			}
		}
		return lo;
	}

	public double progress(final double totalXp) {
		int level = levelFor(totalXp);
		if (level >= maxLevel()) {
			return 1.0;
		}
		double span = cumulative[level + 1] - cumulative[level];
		return span <= 0 ? 1.0 : Math.max(0.0, Math.min(1.0, (totalXp - cumulative[level]) / span));
	}

	public double xpIntoLevel(final double totalXp) {
		return totalXp - cumulative[levelFor(totalXp)];
	}

	public double xpSpanOfLevel(final int level) {
		if (level >= maxLevel()) {
			return 0.0;
		}
		return cumulative[level + 1] - cumulative[level];
	}
}
