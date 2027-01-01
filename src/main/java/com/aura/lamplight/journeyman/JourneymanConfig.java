package com.aura.lamplight.journeyman;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JourneymanConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "journeyman.json";
	private static volatile JourneymanConfig instance;

	public String note = "All Journeyman tuning. XP values are 'Skill XP'. A reasonable active minute of play in any "
		+ "single theme should pay roughly xpReferencePerMinute before anti-grind..";

	public boolean enabled = true;

	public int maxLevel = 100;
	public double xpScale = 1.0;

	public double curveFlat = 45.0;
	public double curveLinear = 14.0;
	public double curvePowerScale = 0.0105;
	public double curvePower = 2.75;
	public double xpReferencePerMinute = 50.0;

	public int abilityPointInterval = 5;
	public int abilityPointsPerInterval = 2;

	public int advancementPointsPerMilestone = 5;
	public int advancementPointsPerTree = 1;
	public int advancementPointsCap = 20;

	public double attributeSoftCap = 70.0;

	public double intMaxMana = 1.1;
	public double intManaRegenPct = 0.012;
	public double intManaEfficiencyPct = 0.0075;
	public double intStatusScalingPct = 0.008;
	public double intPotionPct = 0.008;
	public double intEnchantQualityPct = 0.006;
	public double intSpellCooldownPct = 0.006;

	public double strMeleeDamagePct = 0.008;
	public double strHeavyDamagePct = 0.010;
	public double strGatherSpeedPct = 0.012;
	public double strLoadCapacity = 0.50;
	public double strShieldCooldownPct = 0.008;

	public double conMaxHealth = 0.25;
	public double conPhysicalResistPct = 0.0022;
	public double conMagicalResistPct = 0.0022;
	public double conHealingPct = 0.010;
	public double conStatusResistPct = 0.006;
	public double conHungerPct = 0.004;
	public double conLoadCapacity = 0.40;

	public double dexLightDamagePct = 0.010;
	public double dexAttackSpeedPct = 0.005;
	public double dexBowDamagePct = 0.009;
	public double dexDrawSpeedPct = 0.005;
	public double dexMoveSpeedPct = 0.0015;
	public double dexCritChance = 0.003;
	public double dexDodgeChance = 0.0015;
	public double dexFallReductionPct = 0.006;

	public double capManaEfficiency = 0.55;
	public double capCooldownReduction = 0.60;
	public double capResistance = 0.60;
	public double capDodge = 0.35;
	public double capCrit = 0.60;
	public double capMoveSpeed = 0.35;

	public int thresholdLow = 20;
	public int thresholdHigh = 40;

	public int spellweaveIntThreshold = 10;

	public double repeatHalfLifeSeconds = 90.0;
	public double repeatThresholdXp = 140.0;
	public double repeatSharpness = 1.2;
	public double repeatFloor = 0.12;

	public double areaHalfLifeSeconds = 240.0;
	public double areaThresholdXp = 420.0;
	public double areaSharpness = 1.3;
	public double areaFloor = 0.15;
	public int areaCellSize = 12;

	public double craftHalfLifeSeconds = 120.0;
	public double craftThresholdXp = 14.0;
	public double craftSharpness = 1.6;
	public double craftFloor = 0.05;

	public double spawnerMobMultiplier = 0.30;
	public double abilityChainBlockMultiplier = 0.40;

	public double movementXpPerBlock = 0.018;
	public double movementCapPerMinute = 7.0;

	public double varietyWindowSeconds = 60.0;
	public double varietyBonusPerTheme = 0.05;
	public double varietyBonusMax = 0.25;

	public double[] qualityStatBand = {-0.08, 0.0, 0.03, 0.06, 0.09, 0.14};
	public double[] armorWeightBand = {0.10, 0.0, -0.04, -0.08, -0.12, -0.20};
	public double[] weaponSpeedBand = {-0.04, 0.0, 0.015, 0.03, 0.045, 0.07};
	public double[] drawTimeBand = {0.08, 0.0, -0.03, -0.06, -0.09, -0.14};
	public double[] shieldCooldownBand = {0.15, 0.0, -0.08, -0.16, -0.24, -0.40};
	public double[] biteWaitBand = {0.10, 0.0, -0.05, -0.10, -0.15, -0.25};
	public double[] toolReachBand = {0.0, 0.0, 0.0, 0.25, 0.25, 0.5};

	public double hardenedToughness = 0.5;
	public double hardenedArmorPen = 0.04;
	public int steadySwingMaxStacks = 5;
	public int steadySwingWindowTicks = 40;
	public double[] qualityRequirementScale = {0.90, 1.00, 1.04, 1.08, 1.12, 1.20};
	public boolean randomizeCraftQuality = false;
	public double randomDropOneTier = 0.25;
	public double randomDropTwoTiers = 0.05;
	public boolean qualityOnLoot = true;
	public boolean qualityOnTrades = true;
	public double[] lootQualityWeights = {10.0, 55.0, 25.0, 9.0, 1.0};

	public double refineBaseMaterials = 2.0;
	public double refineMaterialsPerTier = 2.0;
	public double refineMaxCost = 24.0;
	public int refineXpLevels = 0;

	public double loadBase = 9.0;
	public double overloadSharpness = 1.7;
	public double overloadMaxPenalty = 0.60;
	public double overloadMoveFactor = 0.45;
	public double overloadRegenFactor = 1.0;
	public double lightGearManaRegenBonus = 0.10;
	public double heavyGearRegenPenalty = 0.08;

	public double requirementPenaltyMax = 0.60;
	public double requirementPenaltyScaleBase = 6.0;
	public double requirementPenaltyScalePerReq = 0.5;

	public double salvageBaseYield = 0.40;
	public double salvageMaxYield = 0.90;
	public double[] salvageQualityBand = {-0.15, 0.0, 0.15, 0.30, 0.50, 0.75};
	public double salvageOwnWorkBonus = 0.15;

	public boolean allowSelfRespec = true;
	public int respecCostLevels = 30;

	// Warlock pacts. Pacting frees Sorcery points, so tune these against respecCostLevels.
	public int warlockPactCostLevels = 5;
	public int warlockBreakCostLevels = 15;
	public int warlockBreakCostShards = 1;

	public double abilityCooldownMultiplier = 1.0;
	public double abilityManaMultiplier = 1.0;
	public int abilityReadyTicks = 100;

	public static JourneymanConfig get() {
		JourneymanConfig local = instance;
		if (local == null) {
			synchronized (JourneymanConfig.class) {
				local = instance;
				if (local == null) {
					local = load();
					instance = local;
				}
			}
		}
		return local;
	}

	public static synchronized JourneymanConfig reload() {
		instance = load();
		return instance;
	}

	public static synchronized void setForTesting(final JourneymanConfig config) {
		config.sanitize();
		instance = config;
	}

	private static JourneymanConfig load() {
		Path path = file();
		JourneymanConfig config = null;
		if (Files.isRegularFile(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				config = GSON.fromJson(reader, JourneymanConfig.class);
			} catch (Exception e) {
				Journeyman.LOGGER.error("Could not read {}; using defaults", path, e);
			}
		}
		boolean fresh = config == null;
		if (fresh) {
			config = new JourneymanConfig();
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
			Journeyman.LOGGER.warn("Could not write {}", file(), e);
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public double quality(final int tierIndex) {
		return qualityStatBand[clampIndex(tierIndex, qualityStatBand.length)];
	}

	public double handling(final com.aura.lamplight.journeyman.gear.Handling.Type type, final int tierIndex) {
		double[] band = switch (type) {
			case ARMOR_WEIGHT -> armorWeightBand;
			case ATTACK_SPEED -> weaponSpeedBand;
			case DRAW_TIME -> drawTimeBand;
			case DISABLE_COOLDOWN -> shieldCooldownBand;
			case BITE_WAIT -> biteWaitBand;
			case BLOCK_REACH -> toolReachBand;
		};
		return band[clampIndex(tierIndex, band.length)];
	}

	public double qualityRequirement(final int tierIndex) {
		return qualityRequirementScale[clampIndex(tierIndex, qualityRequirementScale.length)];
	}

	public double salvageQuality(final int tierIndex) {
		return salvageQualityBand[clampIndex(tierIndex, salvageQualityBand.length)];
	}

	private static int clampIndex(final int i, final int length) {
		return Math.max(0, Math.min(length - 1, i));
	}

	private void sanitize() {
		JourneymanConfig d = new JourneymanConfig();
		maxLevel = Math.max(1, Math.min(1000, maxLevel));
		xpScale = Math.max(0.0, xpScale);
		curveFlat = Math.max(1.0, curveFlat);
		curveLinear = Math.max(0.0, curveLinear);
		curvePowerScale = Math.max(0.0, curvePowerScale);
		curvePower = Math.max(1.0, Math.min(6.0, curvePower));
		abilityPointInterval = Math.max(1, abilityPointInterval);
		abilityPointsPerInterval = Math.max(0, abilityPointsPerInterval);
		advancementPointsPerMilestone = Math.max(1, advancementPointsPerMilestone);
		advancementPointsPerTree = Math.max(0, advancementPointsPerTree);
		advancementPointsCap = Math.max(0, advancementPointsCap);
		attributeSoftCap = Math.max(5.0, attributeSoftCap);
		repeatHalfLifeSeconds = Math.max(1.0, repeatHalfLifeSeconds);
		repeatThresholdXp = Math.max(0.1, repeatThresholdXp);
		areaHalfLifeSeconds = Math.max(1.0, areaHalfLifeSeconds);
		areaThresholdXp = Math.max(0.1, areaThresholdXp);
		craftHalfLifeSeconds = Math.max(1.0, craftHalfLifeSeconds);
		craftThresholdXp = Math.max(0.1, craftThresholdXp);
		areaCellSize = Math.max(2, areaCellSize);
		repeatFloor = clamp01(repeatFloor);
		areaFloor = clamp01(areaFloor);
		craftFloor = clamp01(craftFloor);
		qualityStatBand = fit(qualityStatBand, d.qualityStatBand);
		armorWeightBand = fit(armorWeightBand, d.armorWeightBand);
		weaponSpeedBand = fit(weaponSpeedBand, d.weaponSpeedBand);
		drawTimeBand = fit(drawTimeBand, d.drawTimeBand);
		shieldCooldownBand = fit(shieldCooldownBand, d.shieldCooldownBand);
		biteWaitBand = fit(biteWaitBand, d.biteWaitBand);
		toolReachBand = fit(toolReachBand, d.toolReachBand);
		steadySwingMaxStacks = Math.max(0, steadySwingMaxStacks);
		steadySwingWindowTicks = Math.max(1, steadySwingWindowTicks);
		qualityRequirementScale = fit(qualityRequirementScale, d.qualityRequirementScale);
		lootQualityWeights = fit(lootQualityWeights, d.lootQualityWeights);
		salvageQualityBand = fit(salvageQualityBand, d.salvageQualityBand);
		abilityCooldownMultiplier = Math.max(0.0, abilityCooldownMultiplier);
		abilityManaMultiplier = Math.max(0.0, abilityManaMultiplier);
		abilityReadyTicks = Math.max(20, abilityReadyTicks);
		loadBase = Math.max(1.0, loadBase);
	}

	private static double clamp01(final double v) {
		return Math.max(0.0, Math.min(1.0, v));
	}

	private static double[] fit(final double[] value, final double[] fallback) {
		if (value == null || value.length != fallback.length) {
			return fallback.clone();
		}
		return value;
	}
}
