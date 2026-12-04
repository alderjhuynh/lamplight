package com.aura.lamplight.almanac;

public record AlmanacDate(
        long totalDays,
        int year,
        int month,
        int dayOfMonth,
        int dayOfYear,
        int daysPerYear,
        Season season,
        SubSeason subSeason) {

    public float dayPhase() {
        return (dayOfYear + 0.5f) * 4.0f / daysPerYear;
    }

    public float monthPhase() {
        return (month - 1 + 0.5f) / AlmanacSettings.MONTHS_PER_SEASON;
    }

    public float yearFraction() {
        return (dayOfYear + 0.5f) / daysPerYear;
    }

    public SeasonBlend blend() {
        return SeasonBlend.ofPhase(dayPhase());
    }

    public SeasonBlend monthBlend() {
        return SeasonBlend.ofPhase(monthPhase());
    }
}
