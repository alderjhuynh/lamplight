package com.aura.lamplight.arcanum.client.fx;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SpeedFxConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean enabled = true;
    public float intensity = 1.0F;
    public float streaks = 0.05F;
    public float blur = 0.6F;
    public boolean worldWind = true;
    public float startSpeed = 0.5F;
    public float fullSpeed = 1.0F;

    private static SpeedFxConfig instance;

    public static SpeedFxConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static SpeedFxConfig load() {
        Path path = file();
        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                SpeedFxConfig loaded = GSON.fromJson(reader, SpeedFxConfig.class);
                if (loaded != null) {
                    loaded.clamp();
                    return loaded;
                }
            } catch (Exception ignored) {
            }
        }

        SpeedFxConfig fresh = new SpeedFxConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        clamp();
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) {
                GSON.toJson(this, writer);
            }
        } catch (IOException ignored) {
        }
    }

    public float clampedIntensity() {
        return clamp01(intensity, 2.0F);
    }

    private void clamp() {
        intensity = clamp01(intensity, 2.0F);
        streaks = clamp01(streaks, 1.0F);
        blur = clamp01(blur, 1.0F);
        startSpeed = Math.max(0.05F, Math.min(startSpeed, 3.0F));
        fullSpeed = Math.max(startSpeed + 0.05F, Math.min(fullSpeed, 4.0F));
    }

    private static float clamp01(final float value, final float max) {
        return value < 0.0F ? 0.0F : (value > max ? max : value);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lamplight-speed-fx.json");
    }
}
