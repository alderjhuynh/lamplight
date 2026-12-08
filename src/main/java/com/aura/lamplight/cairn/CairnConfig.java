package com.aura.lamplight.cairn;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CairnConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "cairn.json";
	private static volatile CairnConfig instance;

	public String note = "Per-band arrays have 5 entries: index 0 = band 1 ... index 4 = band 5. "
		+ "ringEdges are the 4 distances (blocks, horizontal) where bands 2,3,4,5 begin.";

	public boolean enabled = true;

	public double[] ringEdges = {1000.0, 3000.0, 6000.0, 10000.0};
	public boolean scaleRingsByDimension = true;

	public double spawnBubbleRadius = 64.0;

	public int modifierCap = 1;
	public double deepCaveBelowY = 0.0;
	public double challengeStructureRadius = 48.0;
	public List<String> challengeStructures = new ArrayList<>();

	public List<String> excludedEntityTypes = new ArrayList<>(List.of(
		"minecraft:ender_dragon", "minecraft:wither", "minecraft:warden"));

	public double[] healthMultiplier = {1.00, 1.35, 1.80, 2.40, 3.20};
	public double[] damageMultiplier = {1.00, 1.15, 1.35, 1.60, 1.90};
	public double[] speedMultiplier = {1.00, 1.00, 1.04, 1.08, 1.12};
	public double[] knockbackResistance = {0.00, 0.00, 0.05, 0.10, 0.15};

	public double[] gearChance = {0.00, 0.05, 0.15, 0.30, 0.50};
	public String[] gearMaterial = {"", "leather", "chainmail", "iron", "diamond"};
	public String[] gearWeapon = {"", "", "minecraft:stone_sword", "minecraft:iron_sword", "minecraft:diamond_sword"};

	public double soundPitchDropPerBand = 0.04;
	public double soundPitchFloor = 0.6;
	public double soundVolumeRisePerBand = 0.05;
	public double soundVolumeCap = 1.3;

	public double[] renderScale = {1.00, 1.03, 1.07, 1.12, 1.18};

	public String[] tint = {"#FFFFFF", "#FFFFFF", "#E6E8EC", "#C4CEDC", "#9AA9C4"};

	public String[] particle = {"", "", "", "minecraft:ash", "minecraft:soul_fire_flame"};
	public int[] particleIntervalMin = {0, 0, 0, 10, 5};
	public int[] particleIntervalMax = {0, 0, 0, 15, 8};
	public int[] particleMaxAlive = {0, 0, 0, 3, 6};
	public int particleLifetimeTicks = 40;
	public int particleBudgetPerClientTick = 8;
	public double particleMaxDistance = 32.0;

	public int healthBarTicks = 60;
	public boolean healthBarShowBandWhenSneaking = true;

	public double[] xpMultiplier = {1.0, 1.25, 1.6, 2.0, 2.5};

	public boolean abilitiesEnabled = true;
	public int abilityMinBand = 3;
	public double[] skeletonLeadFactor = {0.0, 0.0, 0.6, 0.85, 1.0};
	public double skeletonArrowSpeedFactor = 0.94;
	public double playerMotionSmoothing = 0.5;
	public double playerMotionMaxSpeed = 3.0;
	public double[] zombieLungeSpeed = {0.0, 0.0, 0.38, 0.42, 0.46};
	public double zombieLungeHop = 0.10;
	public double zombieLungeMinRange = 2.5;
	public double zombieLungeMaxRange = 5.0;
	public double zombieLungeMaxHeightDiff = 1.5;
	public int[] zombieLungeCooldownTicks = {0, 0, 80, 65, 50};
	public int[] creeperFuseTicks = {30, 30, 26, 22, 18};
	public int[] creeperBlastRadius = {3, 3, 4, 4, 5};

	private transient int[] tintRgb = new int[BandMath.BANDS];
	private transient List<Identifier> challengeIds = List.of();
	private transient List<Identifier> challengeTags = List.of();
	private transient List<Identifier> excludedIds = List.of();

	public static CairnConfig get() {
		CairnConfig local = instance;
		if (local == null) {
			synchronized (CairnConfig.class) {
				local = instance;
				if (local == null) {
					local = load();
					instance = local;
				}
			}
		}
		return local;
	}

	public static synchronized CairnConfig reload() {
		instance = load();
		return instance;
	}

	private static CairnConfig load() {
		Path path = file();
		CairnConfig config = null;
		if (Files.isRegularFile(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				config = GSON.fromJson(reader, CairnConfig.class);
			} catch (Exception e) {
				Cairn.LOGGER.error("Could not read {}; using defaults", path, e);
			}
		}
		boolean fresh = config == null;
		if (fresh) {
			config = new CairnConfig();
		}
		config.sanitize();
		if (fresh && !Files.isRegularFile(path)) {
			config.save();
		}
		return config;
	}

	public void save() {
		try {
			Files.createDirectories(file().getParent());
			try (Writer writer = Files.newBufferedWriter(file())) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			Cairn.LOGGER.warn("Could not write {}", file(), e);
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public double at(double[] table, int band) {
		return table[BandMath.index(band)];
	}

	public int atInt(int[] table, int band) {
		return table[BandMath.index(band)];
	}

	public String atString(String[] table, int band) {
		return table[BandMath.index(band)];
	}

	public int tintArgb(int band) {
		return 0xFF000000 | tintRgb[BandMath.index(band)];
	}

	public boolean hasTint(int band) {
		return (tintRgb[BandMath.index(band)] & 0xFFFFFF) != 0xFFFFFF;
	}

	public List<Identifier> challengeStructureIds() {
		return challengeIds;
	}

	public List<Identifier> challengeStructureTags() {
		return challengeTags;
	}

	public boolean isExcluded(Identifier entityTypeId) {
		return excludedIds.contains(entityTypeId);
	}

	private void sanitize() {
		CairnConfig d = new CairnConfig();

		ringEdges = fitEdges(ringEdges, d.ringEdges);
		spawnBubbleRadius = Math.max(0.0, spawnBubbleRadius);
		modifierCap = Math.max(0, Math.min(4, modifierCap));
		challengeStructureRadius = Math.max(0.0, challengeStructureRadius);
		if (challengeStructures == null) challengeStructures = new ArrayList<>();
		if (excludedEntityTypes == null) excludedEntityTypes = new ArrayList<>();

		healthMultiplier = fit("healthMultiplier", healthMultiplier, d.healthMultiplier, 0.05, 100.0);
		damageMultiplier = fit("damageMultiplier", damageMultiplier, d.damageMultiplier, 0.0, 100.0);
		speedMultiplier = fit("speedMultiplier", speedMultiplier, d.speedMultiplier, 0.1, 4.0);
		knockbackResistance = fit("knockbackResistance", knockbackResistance, d.knockbackResistance, 0.0, 1.0);
		gearChance = fit("gearChance", gearChance, d.gearChance, 0.0, 1.0);
		gearMaterial = fit("gearMaterial", gearMaterial, d.gearMaterial);
		gearWeapon = fit("gearWeapon", gearWeapon, d.gearWeapon);

		soundPitchDropPerBand = Math.max(0.0, soundPitchDropPerBand);
		soundPitchFloor = Math.max(0.1, Math.min(2.0, soundPitchFloor));
		soundVolumeRisePerBand = Math.max(0.0, soundVolumeRisePerBand);
		soundVolumeCap = Math.max(0.0, soundVolumeCap);

		renderScale = fit("renderScale", renderScale, d.renderScale, 0.25, 4.0);
		tint = fit("tint", tint, d.tint);
		tintRgb = new int[BandMath.BANDS];
		for (int i = 0; i < BandMath.BANDS; i++) {
			tintRgb[i] = parseRgb(tint[i]);
		}

		particle = fit("particle", particle, d.particle);
		particleIntervalMin = fit("particleIntervalMin", particleIntervalMin, d.particleIntervalMin, 0, 6000);
		particleIntervalMax = fit("particleIntervalMax", particleIntervalMax, d.particleIntervalMax, 0, 6000);
		for (int i = 0; i < BandMath.BANDS; i++) {
			particleIntervalMax[i] = Math.max(particleIntervalMax[i], particleIntervalMin[i]);
		}
		particleMaxAlive = fit("particleMaxAlive", particleMaxAlive, d.particleMaxAlive, 0, 64);
		particleLifetimeTicks = Math.max(1, particleLifetimeTicks);
		particleBudgetPerClientTick = Math.max(0, particleBudgetPerClientTick);
		particleMaxDistance = Math.max(0.0, particleMaxDistance);

		healthBarTicks = Math.max(1, healthBarTicks);
		xpMultiplier = fit("xpMultiplier", xpMultiplier, d.xpMultiplier, 0.0, 100.0);

		abilityMinBand = Math.max(BandMath.MIN_BAND, Math.min(BandMath.MAX_BAND, abilityMinBand));
		skeletonLeadFactor = fit("skeletonLeadFactor", skeletonLeadFactor, d.skeletonLeadFactor, 0.0, 1.0);
		skeletonArrowSpeedFactor = Math.max(0.1, Math.min(1.0, skeletonArrowSpeedFactor));
		playerMotionSmoothing = Math.max(0.05, Math.min(1.0, playerMotionSmoothing));
		playerMotionMaxSpeed = Math.max(0.1, playerMotionMaxSpeed);
		zombieLungeSpeed = fit("zombieLungeSpeed", zombieLungeSpeed, d.zombieLungeSpeed, 0.0, 3.0);
		zombieLungeCooldownTicks = fit("zombieLungeCooldownTicks", zombieLungeCooldownTicks, d.zombieLungeCooldownTicks, 1, 12000);
		creeperFuseTicks = fit("creeperFuseTicks", creeperFuseTicks, d.creeperFuseTicks, 1, 32767);
		creeperBlastRadius = fit("creeperBlastRadius", creeperBlastRadius, d.creeperBlastRadius, 1, 100);

		List<Identifier> ids = new ArrayList<>();
		List<Identifier> tags = new ArrayList<>();
		for (String entry : challengeStructures) {
			boolean isTag = entry != null && entry.startsWith("#");
			Identifier id = entry == null ? null : Identifier.tryParse(isTag ? entry.substring(1) : entry);
			if (id == null) {
				Cairn.LOGGER.warn("cairn.json: ignoring invalid challengeStructures entry '{}'", entry);
			} else {
				(isTag ? tags : ids).add(id);
			}
		}
		challengeIds = List.copyOf(ids);
		challengeTags = List.copyOf(tags);

		List<Identifier> excluded = new ArrayList<>();
		for (String entry : excludedEntityTypes) {
			Identifier id = entry == null ? null : Identifier.tryParse(entry);
			if (id == null) {
				Cairn.LOGGER.warn("cairn.json: ignoring invalid excludedEntityTypes entry '{}'", entry);
			} else {
				excluded.add(id);
			}
		}
		excludedIds = List.copyOf(excluded);
	}

	private static double[] fitEdges(double[] value, double[] def) {
		if (value == null || value.length != BandMath.BANDS - 1) {
			Cairn.LOGGER.warn("cairn.json: ringEdges must have {} entries; using defaults", BandMath.BANDS - 1);
			return def.clone();
		}
		double[] out = value.clone();
		for (int i = 0; i < out.length; i++) {
			out[i] = Math.max(0.0, out[i]);
		}
		java.util.Arrays.sort(out);
		return out;
	}

	private static double[] fit(String name, double[] value, double[] def, double min, double max) {
		if (value == null || value.length != BandMath.BANDS) {
			Cairn.LOGGER.warn("cairn.json: '{}' must have {} entries; using defaults", name, BandMath.BANDS);
			return def.clone();
		}
		double[] out = value.clone();
		for (int i = 0; i < out.length; i++) {
			out[i] = Math.max(min, Math.min(max, out[i]));
		}
		return out;
	}

	private static int[] fit(String name, int[] value, int[] def, int min, int max) {
		if (value == null || value.length != BandMath.BANDS) {
			Cairn.LOGGER.warn("cairn.json: '{}' must have {} entries; using defaults", name, BandMath.BANDS);
			return def.clone();
		}
		int[] out = value.clone();
		for (int i = 0; i < out.length; i++) {
			out[i] = Math.max(min, Math.min(max, out[i]));
		}
		return out;
	}

	private static String[] fit(String name, String[] value, String[] def) {
		if (value == null || value.length != BandMath.BANDS) {
			Cairn.LOGGER.warn("cairn.json: '{}' must have {} entries; using defaults", name, BandMath.BANDS);
			return def.clone();
		}
		String[] out = value.clone();
		for (int i = 0; i < out.length; i++) {
			if (out[i] == null) out[i] = "";
		}
		return out;
	}

	private static int parseRgb(String hex) {
		if (hex == null) return 0xFFFFFF;
		String s = hex.trim();
		if (s.startsWith("#")) s = s.substring(1);
		if (s.length() != 6) return 0xFFFFFF;
		try {
			return Integer.parseInt(s, 16) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			return 0xFFFFFF;
		}
	}
}
