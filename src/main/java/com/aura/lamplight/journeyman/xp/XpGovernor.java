package com.aura.lamplight.journeyman.xp;

import com.aura.lamplight.journeyman.JourneymanConfig;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class XpGovernor {
	private static final int CLEAN_THRESHOLD = 256;

	private final Map<String, Meter> repeat = new HashMap<>();
	private final Map<String, Meter> area = new HashMap<>();
	private final Map<String, Meter> craft = new HashMap<>();
	private final EnumMap<XpTheme, Long> lastThemeTick = new EnumMap<>(XpTheme.class);

	private double movementTokens = -1.0;
	private long movementLastTick;

	public record Result(double xp, double repeatFactor, double areaFactor, double craftFactor, double varietyBonus) {
		public double totalMultiplier(final double base) {
			return base <= 0 ? 0 : xp / base;
		}
	}

	public enum Kind {
		WORLD,
		CRAFT,
		ACTION,
		NONE
	}

	public Result award(
		final XpSource source,
		final Kind kind,
		final String actionKey,
		final String areaKeyA,
		final String areaKeyB,
		final double base,
		final long nowTick,
		final double extraMultiplier
	) {
		JourneymanConfig c = JourneymanConfig.get();
		double rf = 1.0;
		double af = 1.0;
		double cf = 1.0;

		if (kind == Kind.WORLD || kind == Kind.ACTION) {
			rf = factor(repeat, actionKey, nowTick, c.repeatHalfLifeSeconds, c.repeatThresholdXp, c.repeatSharpness, c.repeatFloor);
		}
		if (kind == Kind.WORLD && areaKeyA != null) {
			double fa = factor(area, areaKeyA, nowTick, c.areaHalfLifeSeconds, c.areaThresholdXp, c.areaSharpness, c.areaFloor);
			double fb = areaKeyB == null ? 1.0
				: factor(area, areaKeyB, nowTick, c.areaHalfLifeSeconds, c.areaThresholdXp, c.areaSharpness, c.areaFloor);
			af = Math.min(fa, fb);
		}
		if (kind == Kind.CRAFT) {
			cf = factor(craft, actionKey, nowTick, c.craftHalfLifeSeconds, c.craftThresholdXp, c.craftSharpness, c.craftFloor);
		}

		double variety = 0.0;
		if (source.countsForVariety()) {
			variety = varietyBonus(source.theme(), nowTick, c);
		}

		if (base > 0) {
			if (kind == Kind.WORLD || kind == Kind.ACTION) {
				add(repeat, actionKey, base, nowTick, c.repeatHalfLifeSeconds);
			}
			if (kind == Kind.WORLD && areaKeyA != null) {
				add(area, areaKeyA, base, nowTick, c.areaHalfLifeSeconds);
				if (areaKeyB != null) {
					add(area, areaKeyB, base, nowTick, c.areaHalfLifeSeconds);
				}
			}
			if (kind == Kind.CRAFT) {
				add(craft, actionKey, base, nowTick, c.craftHalfLifeSeconds);
			}
			if (repeat.size() + area.size() + craft.size() > CLEAN_THRESHOLD) {
				clean(nowTick, c);
			}
		}

		double xp = base * rf * af * cf * (1.0 + variety) * extraMultiplier * c.xpScale;
		return new Result(Math.max(0.0, xp), rf, af, cf, variety);
	}

	public double movement(final double blocks, final long nowTick) {
		JourneymanConfig c = JourneymanConfig.get();
		double capacity = c.movementCapPerMinute;
		double refillPerTick = c.movementCapPerMinute / (60.0 * 20.0);
		if (movementTokens < 0) {
			movementTokens = capacity * 0.25;
			movementLastTick = nowTick;
		}
		movementTokens = Math.min(capacity, movementTokens + Math.max(0, nowTick - movementLastTick) * refillPerTick);
		movementLastTick = nowTick;
		double wanted = blocks * c.movementXpPerBlock;
		double granted = Math.min(wanted, movementTokens);
		movementTokens -= granted;
		return granted * c.xpScale;
	}

	public double currentVarietyBonus(final long nowTick) {
		return countThemes(nowTick, JourneymanConfig.get()) > 1
			? Math.min(JourneymanConfig.get().varietyBonusMax,
				JourneymanConfig.get().varietyBonusPerTheme * (countThemes(nowTick, JourneymanConfig.get()) - 1))
			: 0.0;
	}

	private double varietyBonus(final XpTheme theme, final long nowTick, final JourneymanConfig c) {
		lastThemeTick.put(theme, nowTick);
		int n = countThemes(nowTick, c);
		return n <= 1 ? 0.0 : Math.min(c.varietyBonusMax, c.varietyBonusPerTheme * (n - 1));
	}

	private int countThemes(final long nowTick, final JourneymanConfig c) {
		long window = (long) (c.varietyWindowSeconds * 20.0);
		int n = 0;
		for (Long last : lastThemeTick.values()) {
			if (nowTick - last <= window) {
				n++;
			}
		}
		return n;
	}

	private static double factor(
		final Map<String, Meter> map, final String key, final long now,
		final double halfLifeSeconds, final double threshold, final double sharpness, final double floor
	) {
		Meter meter = map.get(key);
		if (meter == null) {
			return 1.0;
		}
		double score = meter.current(now, halfLifeSeconds);
		return Math.max(floor, 1.0 / (1.0 + Math.pow(score / threshold, sharpness)));
	}

	private static void add(final Map<String, Meter> map, final String key, final double amount, final long now, final double halfLifeSeconds) {
		map.computeIfAbsent(key, k -> new Meter()).add(amount, now, halfLifeSeconds);
	}

	private void clean(final long now, final JourneymanConfig c) {
		prune(repeat, now, c.repeatHalfLifeSeconds);
		prune(area, now, c.areaHalfLifeSeconds);
		prune(craft, now, c.craftHalfLifeSeconds);
	}

	private static void prune(final Map<String, Meter> map, final long now, final double halfLifeSeconds) {
		Iterator<Map.Entry<String, Meter>> it = map.entrySet().iterator();
		while (it.hasNext()) {
			if (it.next().getValue().current(now, halfLifeSeconds) < 0.5) {
				it.remove();
			}
		}
	}

	private static final class Meter {
		private double score;
		private long tick;

		double current(final long now, final double halfLifeSeconds) {
			double dt = Math.max(0, now - tick);
			return score * Math.pow(0.5, dt / (halfLifeSeconds * 20.0));
		}

		void add(final double amount, final long now, final double halfLifeSeconds) {
			score = current(now, halfLifeSeconds) + amount;
			tick = now;
		}
	}
}
