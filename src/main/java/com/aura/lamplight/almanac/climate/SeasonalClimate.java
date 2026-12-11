package com.aura.lamplight.almanac.climate;

import com.aura.lamplight.almanac.AlmanacCalendar;
import com.aura.lamplight.almanac.AlmanacDate;
import com.aura.lamplight.almanac.AlmanacGameRules;
import com.aura.lamplight.almanac.AlmanacSettings;
import com.aura.lamplight.mixin.almanac.BiomeAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public final class SeasonalClimate {
    public static final float RAIN_THRESHOLD = 0.15f;
    private static final float FULL_SWING_UP_TO = 0.8f;
    private static final float DAMPED_FROM = 1.2f;
    private static final float DRY_HOT_BASE_TEMPERATURE = 1.0f;
    private static final float PEAK_YEAR_FRACTION = 0.375f;

    private SeasonalClimate() {
    }

    public static boolean isActive(final Level level) {
        if (!AlmanacSettings.current().seasonalWeather() || !AlmanacGameRules.seasonsEnabled(level)) {
            return false;
        }
        final DimensionType dimension = level.dimensionType();
        return dimension.hasSkyLight() && !dimension.hasCeiling();
    }

    public static float rawOffset(final AlmanacDate date, final AlmanacSettings settings) {
        final float mid = (settings.summerPeakOffset() + settings.winterTroughOffset()) * 0.5f;
        final float amplitude = (settings.summerPeakOffset() - settings.winterTroughOffset()) * 0.5f;
        return mid + amplitude * (float) Math.cos(2.0 * Math.PI * (date.yearFraction() - PEAK_YEAR_FRACTION));
    }

    public static float damping(final float baseTemperature, final AlmanacSettings settings) {
        if (baseTemperature <= FULL_SWING_UP_TO) {
            return 1.0f;
        }
        if (baseTemperature >= DAMPED_FROM) {
            return settings.tropicalDamping();
        }
        final float t = (baseTemperature - FULL_SWING_UP_TO) / (DAMPED_FROM - FULL_SWING_UP_TO);
        return 1.0f + (settings.tropicalDamping() - 1.0f) * t;
    }

    public static float temperature(final Level level, final Biome biome, final BlockPos pos) {
        final float vanilla = ((BiomeAccessor) (Object) biome).lamplight$heightAdjustedTemperature(pos, level.getSeaLevel());
        if (!isActive(level)) {
            return vanilla;
        }
        final AlmanacSettings settings = AlmanacSettings.current();
        final AlmanacDate date = AlmanacCalendar.dateAt(level);
        return vanilla + rawOffset(date, settings) * damping(biome.getBaseTemperature(), settings);
    }

    public static Biome.Precipitation precipitationAt(final Level level, final Biome biome, final BlockPos pos) {
        if (!isActive(level)) {
            return biome.getPrecipitationAt(pos, level.getSeaLevel());
        }
        if (!biome.hasPrecipitation() && !isDryBiomeRainSeason(level, biome)) {
            return Biome.Precipitation.NONE;
        }
        return temperature(level, biome, pos) >= RAIN_THRESHOLD ? Biome.Precipitation.RAIN : Biome.Precipitation.SNOW;
    }

    private static boolean isDryBiomeRainSeason(final Level level, final Biome biome) {
        if (biome.getBaseTemperature() < DRY_HOT_BASE_TEMPERATURE) {
            return false;
        }
        final AlmanacSettings settings = AlmanacSettings.current();
        return rawOffset(AlmanacCalendar.dateAt(level), settings) <= settings.dryBiomeRainBelowOffset();
    }

    public static boolean shouldFreeze(final Level level, final Biome biome, final BlockPos pos) {
        if (!isActive(level)) {
            return biome.shouldFreeze(level, pos);
        }
        if (temperature(level, biome, pos) >= RAIN_THRESHOLD) {
            return false;
        }
        if (level.isInsideBuildHeight(pos.getY()) && level.getBrightness(LightLayer.BLOCK, pos) < 10) {
            final BlockState state = level.getBlockState(pos);
            final FluidState fluid = level.getFluidState(pos);
            if (fluid.is(Fluids.WATER) && state.getBlock() instanceof LiquidBlock) {
                final boolean surroundedByWater = level.isWaterAt(pos.west()) && level.isWaterAt(pos.east())
                        && level.isWaterAt(pos.north()) && level.isWaterAt(pos.south());
                return !surroundedByWater;
            }
        }
        return false;
    }

    public static boolean shouldSnow(final Level level, final Biome biome, final BlockPos pos) {
        if (!isActive(level)) {
            return biome.shouldSnow(level, pos);
        }
        if (precipitationAt(level, biome, pos) != Biome.Precipitation.SNOW) {
            return false;
        }
        if (level.isInsideBuildHeight(pos.getY()) && level.getBrightness(LightLayer.BLOCK, pos) < 10) {
            final BlockState state = level.getBlockState(pos);
            return (state.isAir() || state.is(Blocks.SNOW)) && Blocks.SNOW.defaultBlockState().canSurvive(level, pos);
        }
        return false;
    }

    public static boolean shouldThaw(final Level level, final BlockPos pos, final float margin) {
        if (!isActive(level) || !level.canSeeSky(pos.above())) {
            return false;
        }
        final Biome biome = level.getBiome(pos).value();
        return temperature(level, biome, pos) >= RAIN_THRESHOLD + margin;
    }
}
