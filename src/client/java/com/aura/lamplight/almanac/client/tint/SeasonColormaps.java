package com.aura.lamplight.almanac.client.tint;

import com.aura.lamplight.almanac.Almanac;
import com.aura.lamplight.almanac.Season;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.resources.LegacyStuffWrapper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.ColorMapColorUtil;

import java.io.IOException;

public final class SeasonColormaps implements SimpleSynchronousResourceReloadListener {
	private static final SeasonColormaps INSTANCE = new SeasonColormaps();

	private static volatile int[][] grass = new int[Season.VALUES.length][];
	private static volatile int[][] foliage = new int[Season.VALUES.length][];

	private SeasonColormaps() {
	}

	public static void register() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(INSTANCE);
	}

	public static boolean isLoaded() {
		final int[][] g = grass;
		final int[][] f = foliage;
		for (int i = 0; i < Season.VALUES.length; i++) {
			if (g[i] == null || f[i] == null) {
				return false;
			}
		}
		return true;
	}

	public static int grass(final Season season, final double temperature, final double rainfall) {
		return ColorMapColorUtil.get(temperature, rainfall, grass[season.ordinal()], 0xFF000000);
	}

	public static int foliage(final Season season, final double temperature, final double rainfall) {
		return ColorMapColorUtil.get(temperature, rainfall, foliage[season.ordinal()], 0xFF000000);
	}

	@Override
	public void onResourceManagerReload(final ResourceManager manager) {
		final int[][] newGrass = new int[Season.VALUES.length][];
		final int[][] newFoliage = new int[Season.VALUES.length][];
		for (final Season season : Season.VALUES) {
			newGrass[season.ordinal()] = load(manager, season, "grass");
			newFoliage[season.ordinal()] = load(manager, season, "foliage");
		}
		grass = newGrass;
		foliage = newFoliage;
		SeasonalTint.markDirty();
	}

	private static int[] load(final ResourceManager manager, final Season season, final String kind) {
		final Identifier location = Almanac.id("textures/colormap/" + season.id() + "_" + kind + ".png");
		try {
			final int[] pixels = LegacyStuffWrapper.getPixels(manager, location);
			for (int i = 0; i < pixels.length; i++) {
				pixels[i] |= 0xFF000000;
			}
			return pixels;
		} catch (IOException | RuntimeException e) {
			Almanac.LOGGER.error("Could not load seasonal colormap {}; seasonal tint disabled", location, e);
			return null;
		}
	}

	@Override
	public Identifier getFabricId() {
		return Almanac.id("season_colormaps");
	}
}
