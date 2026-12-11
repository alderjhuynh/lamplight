package com.aura.lamplight.almanac.client.tint;

import com.aura.lamplight.almanac.AlmanacCalendar;
import com.aura.lamplight.almanac.AlmanacGameRules;
import com.aura.lamplight.almanac.AlmanacConfig;
import com.aura.lamplight.almanac.AlmanacDate;
import com.aura.lamplight.almanac.Season;
import com.aura.lamplight.almanac.SeasonBlend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import org.jspecify.annotations.Nullable;

import java.util.Map;

@SuppressWarnings ("all")
public final class SeasonalTint {
	public static final int NONE = 0;

	private static final int BIRCH_VANILLA = 0xFF80A755;
	private static final int[] BIRCH = {0x80A755, 0x81B844, 0xD66800, 0x665026};

	private static final Map<Integer, int[]> GRASS_OVERRIDES = Map.of(
			9470285, new int[]{9470285, 9139538, 9136722, 9411139});
	private static final Map<Integer, int[]> FOLIAGE_OVERRIDES = Map.of(
			10387789, new int[]{10387789, 10057554, 9923156, 9742403});

	private static final double MOTTLE_NOISE_SCALE = 0.0225;
	private static final double MOTTLE_THRESHOLD = 0.25;
	private static final double MOTTLE_TEMPERATURE = 0.85;
	private static final double MOTTLE_RAINFALL = 0.9;

	private static volatile @Nullable SeasonBlend blend;
	private static boolean dirty = true;

	private SeasonalTint() {
	}

	public static void markDirty() {
		dirty = true;
	}

	public static void tick(final Minecraft minecraft) {
		final SeasonBlend wanted = wantedBlend(minecraft);
		if (wanted == null ? blend == null && !dirty : wanted.equals(blend) && !dirty) {
			return;
		}
		blend = wanted;
		dirty = false;
		if (minecraft.level != null) {
			minecraft.levelExtractor.allChanged();
		}
	}

	private static @Nullable SeasonBlend wantedBlend(final Minecraft minecraft) {
		final ClientLevel level = minecraft.level;
		if (level == null || !AlmanacConfig.get().enabled || !AlmanacConfig.get().seasonalTint
				|| !AlmanacGameRules.seasonsEnabled(level) || !SeasonColormaps.isLoaded()) {
			return null;
		}
		final DimensionType dimension = level.dimensionType();
		if (!dimension.hasSkyLight() || dimension.hasCeiling()) {
			return null;
		}
		final AlmanacDate date = AlmanacCalendar.dateAt(level);
		return date.monthBlend();
	}

	public static int grass(final double temperature, final double rainfall) {
		final SeasonBlend b = blend;
		if (b == null) {
			return NONE;
		}
		return lerp(SeasonColormaps.grass(b.from(), temperature, rainfall),
				SeasonColormaps.grass(b.to(), temperature, rainfall), b.t());
	}

	public static int foliage(final double temperature, final double rainfall) {
		final SeasonBlend b = blend;
		if (b == null) {
			return NONE;
		}
		return lerp(SeasonColormaps.foliage(b.from(), temperature, rainfall),
				SeasonColormaps.foliage(b.to(), temperature, rainfall), b.t());
	}

	public static int mottleFoliage(final Biome biome, final int color, final double x, final double z) {
		final SeasonBlend b = blend;
		if (b == null) {
			return color;
		}
		final float autumn = b.weight(Season.AUTUMN);
		if (autumn <= 0.0f || biome.getSpecialEffects().foliageColorOverride().isPresent()) {
			return color;
		}
		final double sample = Biome.BIOME_INFO_NOISE.getValue(x * MOTTLE_NOISE_SCALE, z * MOTTLE_NOISE_SCALE, false);
		if (sample < MOTTLE_THRESHOLD) {
			return color;
		}
		return lerp(color, SeasonColormaps.foliage(Season.AUTUMN, MOTTLE_TEMPERATURE, MOTTLE_RAINFALL), autumn);
	}

	public static int overrideGrass(final int vanilla) {
		return override(GRASS_OVERRIDES.get(vanilla), vanilla);
	}

	public static int overrideFoliage(final int vanilla) {
		return override(FOLIAGE_OVERRIDES.get(vanilla), vanilla);
	}

	private static int override(final int @Nullable [] bySeason, final int vanilla) {
		final SeasonBlend b = blend;
		if (b == null || bySeason == null) {
			return vanilla;
		}
		return lerp(0xFF000000 | bySeason[b.from().ordinal()], 0xFF000000 | bySeason[b.to().ordinal()], b.t());
	}

	public static BlockTintSource birchLeaves() {
		return new BlockTintSource() {
			@Override
			public int color(final BlockState state) {
				return BIRCH_VANILLA;
			}

			@Override
			public int colorInWorld(final BlockState state, final BlockAndTintGetter level, final BlockPos pos) {
				final SeasonBlend b = blend;
				if (b == null) {
					return BIRCH_VANILLA;
				}
				return lerp(0xFF000000 | BIRCH[b.from().ordinal()], 0xFF000000 | BIRCH[b.to().ordinal()], b.t());
			}
		};
	}

	private static int lerp(final int a, final int b, final float t) {
		if (t <= 0.0f) {
			return a;
		}
		if (t >= 1.0f) {
			return b;
		}
		final int r = lerpChannel((a >> 16) & 0xFF, (b >> 16) & 0xFF, t);
		final int g = lerpChannel((a >> 8) & 0xFF, (b >> 8) & 0xFF, t);
		final int bl = lerpChannel(a & 0xFF, b & 0xFF, t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	private static int lerpChannel(final int a, final int b, final float t) {
		return Math.round(a + (b - a) * t);
	}
}
