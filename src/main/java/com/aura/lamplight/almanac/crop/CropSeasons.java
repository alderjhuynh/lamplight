package com.aura.lamplight.almanac.crop;

import com.aura.lamplight.almanac.AlmanacCalendar;
import com.aura.lamplight.almanac.AlmanacConfig;
import com.aura.lamplight.almanac.AlmanacDate;
import com.aura.lamplight.almanac.AlmanacGameRules;
import com.aura.lamplight.almanac.Season;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

public final class CropSeasons {
	public static final float THRIVES = 1.0f;
	public static final float SLOWED = 0.5f;
	public static final float BARELY = 0.2f;

	private static final Map<Block, float[]> PROFILES = new IdentityHashMap<>();

	static {
		register(THRIVES, SLOWED, THRIVES, BARELY, Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES);
		register(THRIVES, SLOWED, THRIVES, SLOWED, Blocks.BEETROOTS);
		register(SLOWED, THRIVES, THRIVES, BARELY, Blocks.PUMPKIN_STEM);
		register(SLOWED, THRIVES, SLOWED, BARELY, Blocks.MELON_STEM);
		register(THRIVES, SLOWED, THRIVES, SLOWED, Blocks.SWEET_BERRY_BUSH);
		register(THRIVES, THRIVES, SLOWED, BARELY, Blocks.COCOA, Blocks.SUGAR_CANE, Blocks.BAMBOO,
				Blocks.BAMBOO_SAPLING, Blocks.TORCHFLOWER_CROP, Blocks.PITCHER_CROP);
		register(SLOWED, THRIVES, THRIVES, SLOWED, Blocks.CACTUS);

		register(THRIVES, THRIVES, SLOWED, BARELY, Blocks.OAK_SAPLING, Blocks.BIRCH_SAPLING,
				Blocks.DARK_OAK_SAPLING, Blocks.JUNGLE_SAPLING, Blocks.MANGROVE_PROPAGULE);
		register(THRIVES, SLOWED, THRIVES, SLOWED, Blocks.SPRUCE_SAPLING);
		register(SLOWED, THRIVES, THRIVES, BARELY, Blocks.ACACIA_SAPLING);
		register(THRIVES, SLOWED, SLOWED, BARELY, Blocks.CHERRY_SAPLING);
		register(SLOWED, SLOWED, THRIVES, SLOWED, Blocks.PALE_OAK_SAPLING);
	}

	private CropSeasons() {
	}

	private static void register(final float spring, final float summer, final float autumn, final float winter,
			final Block... blocks) {
		final float[] profile = {spring, summer, autumn, winter};
		for (final Block block : blocks) {
			PROFILES.put(block, profile);
		}
	}

	public static float @Nullable [] profile(final Block block) {
		return PROFILES.get(block);
	}

	public static boolean thrivesIn(final float[] profile, final Season season) {
		return profile[season.ordinal()] >= THRIVES;
	}

	public static float multiplier(final float[] profile, final AlmanacDate date, final float floor) {
		return Math.max(floor, date.blend().lerp(profile));
	}

	public static boolean allowsTick(final Block block, final ServerLevel level, final BlockPos pos,
			final RandomSource random) {
		final float[] profile = PROFILES.get(block);
		if (profile == null) {
			return true;
		}
		final AlmanacConfig config = AlmanacConfig.get();
		if (!config.enabled || !config.seasonalCrops || !AlmanacGameRules.seasonsEnabled(level)) {
			return true;
		}
		final DimensionType dimension = level.dimensionType();
		if (!dimension.hasSkyLight() || dimension.hasCeiling()) {
			return true;
		}
		if (growsUnderground(level, pos, config)) {
			return true;
		}
		final float multiplier = multiplier(profile, AlmanacCalendar.dateAt(level), config.minimumGrowthMultiplier);
		return multiplier >= 1.0f || random.nextFloat() < multiplier;
	}

	public static boolean growsUnderground(final ServerLevel level, final BlockPos pos, final AlmanacConfig config) {
		return pos.getY() < config.undergroundBelowY && level.getBrightness(LightLayer.SKY, pos) == 0;
	}
}
