package com.aura.lamplight.almanac;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record AlmanacSettings(
        int daysPerMonth,
        int startOffsetDays,
        boolean seasonalWeather,
        float summerPeakOffset,
        float winterTroughOffset,
        float tropicalDamping,
        float dryBiomeRainBelowOffset) {

    public static final int MONTHS_PER_YEAR = 12;
    public static final int MONTHS_PER_SEASON = 3;

    public static final AlmanacSettings DEFAULT = new AlmanacSettings(8, 0, true, 0.25f, -0.85f, 0.25f, -0.6f);

    public static final StreamCodec<ByteBuf, AlmanacSettings> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AlmanacSettings::daysPerMonth,
            ByteBufCodecs.VAR_INT, AlmanacSettings::startOffsetDays,
            ByteBufCodecs.BOOL, AlmanacSettings::seasonalWeather,
            ByteBufCodecs.FLOAT, AlmanacSettings::summerPeakOffset,
            ByteBufCodecs.FLOAT, AlmanacSettings::winterTroughOffset,
            ByteBufCodecs.FLOAT, AlmanacSettings::tropicalDamping,
            ByteBufCodecs.FLOAT, AlmanacSettings::dryBiomeRainBelowOffset,
            AlmanacSettings::new);

    private static volatile AlmanacSettings current;
    private static volatile AlmanacSettings local;

    public AlmanacSettings {
        daysPerMonth = Math.max(1, Math.min(daysPerMonth, 365));
        tropicalDamping = Math.max(0.0f, Math.min(tropicalDamping, 1.0f));
    }

    public int daysPerSeason() {
        return daysPerMonth * MONTHS_PER_SEASON;
    }

    public int daysPerYear() {
        return daysPerMonth * MONTHS_PER_YEAR;
    }

    /** The settings in force right now: synced from the server if connected, else the local config. */
    public static AlmanacSettings current() {
        final AlmanacSettings synced = current;
        if (synced != null) {
            return synced;
        }
        // Cached so repeated calls hand back the same instance (AlmanacCalendar's cache compares by identity).
        AlmanacSettings fromConfig = local;
        if (fromConfig == null) {
            fromConfig = AlmanacConfig.get().toSettings();
            local = fromConfig;
        }
        return fromConfig;
    }

    /** Called when a server's settings arrive. */
    public static void useSynced(final AlmanacSettings settings) {
        current = settings;
    }

    /** Drop any synced settings (disconnect, or config reload) and fall back to the local config. */
    public static void useLocal() {
        current = null;
        local = null;
    }
}
