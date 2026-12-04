package com.aura.lamplight.almanac;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AlmanacConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "almanac.json";
    private static volatile AlmanacConfig instance;

    public String note = "A year is 12 months; a season is 3 months (early/mid/late). The year starts on the first "
            + "day of early spring. daysPerMonth = 8 matches the 8-day moon cycle. Temperatures are in vanilla "
            + "biome-temperature units: rain falls at >= 0.15, snow below. The synced server copy of the calendar and "
            + "weather settings overrides these on clients.";

    public boolean enabled = true;

    public int daysPerMonth = 8;
    public int startOffsetDays = 0;

    public boolean seasonalWeather = true;
    public float summerPeakOffset = 0.25f;
    public float winterTroughOffset = -0.85f;
    public float tropicalDamping = 0.25f;
    public float dryBiomeRainBelowOffset = -0.6f;
    public boolean thaw = true;
    public float thawMargin = 0.05f;

    public boolean seasonalCrops = true;
    public float minimumGrowthMultiplier = 0.1f;
    public int undergroundBelowY = 0;

    public boolean seasonalTint = true;

    public static AlmanacConfig get() {
        AlmanacConfig local = instance;
        if (local == null) {
            synchronized (AlmanacConfig.class) {
                local = instance;
                if (local == null) {
                    local = load();
                    instance = local;
                }
            }
        }
        return local;
    }

    public static synchronized AlmanacConfig reload() {
        instance = load();
        AlmanacSettings.useLocal();
        return instance;
    }

    public AlmanacSettings toSettings() {
        return new AlmanacSettings(daysPerMonth, startOffsetDays, seasonalWeather, summerPeakOffset,
                winterTroughOffset, tropicalDamping, dryBiomeRainBelowOffset);
    }

    private static AlmanacConfig load() {
        final Path path = file();
        AlmanacConfig config = null;
        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                config = GSON.fromJson(reader, AlmanacConfig.class);
            } catch (Exception e) {
                Almanac.LOGGER.error("Could not read {}; using defaults", path, e);
            }
        }
        final boolean fresh = config == null;
        if (fresh) {
            config = new AlmanacConfig();
        }
        config.sanitize();
        if (fresh && !Files.isRegularFile(path)) {
            config.save();
        }
        return config;
    }

    private void sanitize() {
        daysPerMonth = Math.max(1, Math.min(daysPerMonth, 365));
        tropicalDamping = Math.max(0.0f, Math.min(tropicalDamping, 1.0f));
        minimumGrowthMultiplier = Math.max(0.01f, Math.min(minimumGrowthMultiplier, 1.0f));
        thawMargin = Math.max(0.0f, thawMargin);
        if (winterTroughOffset > summerPeakOffset) {
            final float swap = winterTroughOffset;
            winterTroughOffset = summerPeakOffset;
            summerPeakOffset = swap;
        }
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            Almanac.LOGGER.warn("Could not write {}", file(), e);
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }
}
