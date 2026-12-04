package com.aura.lamplight.almanac;

import net.minecraft.world.level.Level;

public final class AlmanacCalendar {
    public static final long TICKS_PER_DAY = 24000L;

    private record Cached(AlmanacSettings settings, long totalDays, AlmanacDate date) {
    }

    private static volatile Cached cache;

    private AlmanacCalendar() {
    }

    public static AlmanacDate dateAt(final Level level) {
        return dateAt(level.getOverworldClockTime());
    }

    public static AlmanacDate dateAt(final long clockTicks) {
        return dateAt(clockTicks, AlmanacSettings.current());
    }

    public static AlmanacDate dateAt(final long clockTicks, final AlmanacSettings settings) {
        final long totalDays = Math.floorDiv(clockTicks, TICKS_PER_DAY) + settings.startOffsetDays();

        final Cached hit = cache;
        if (hit != null && hit.totalDays == totalDays && hit.settings == settings) {
            return hit.date;
        }

        final int daysPerYear = settings.daysPerYear();
        final int dayOfYear = (int) Math.floorMod(totalDays, (long) daysPerYear);
        final int year = (int) Math.floorDiv(totalDays, (long) daysPerYear) + 1;
        final int month0 = dayOfYear / settings.daysPerMonth();
        final int dayOfMonth = dayOfYear % settings.daysPerMonth() + 1;

        final AlmanacDate date = new AlmanacDate(
                totalDays,
                year,
                month0 + 1,
                dayOfMonth,
                dayOfYear,
                daysPerYear,
                Season.VALUES[month0 / AlmanacSettings.MONTHS_PER_SEASON],
                SubSeason.VALUES[month0 % AlmanacSettings.MONTHS_PER_SEASON]);
        cache = new Cached(settings, totalDays, date);
        return date;
    }
}
