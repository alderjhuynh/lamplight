package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class QualityMastery {
	private QualityMastery() {
	}

	public static Quality cap(final Player player) {
		var nodes = Skills.nodes(player);
		if (nodes.hasUnlock("quality:masterwork")) {
			return Quality.MASTERWORK;
		}
		if (nodes.hasUnlock("quality:superior")) {
			return Quality.SUPERIOR;
		}
		if (nodes.hasUnlock("quality:fine")) {
			return Quality.FINE;
		}
		return Quality.PLAIN;
	}

	public static Quality craftTier(final ServerPlayer player) {
		Quality cap = cap(player);
		JourneymanConfig c = JourneymanConfig.get();
		if (!c.randomizeCraftQuality) {
			return cap;
		}
		double roll = player.getRandom().nextDouble();
		Quality result = cap;
		if (roll < c.randomDropTwoTiers) {
			result = cap.lower().lower();
		} else if (roll < c.randomDropTwoTiers + c.randomDropOneTier) {
			result = cap.lower();
		}
		return result;
	}

	public static Quality rollLootTier(final RandomSource random) {
		double[] weights = JourneymanConfig.get().lootQualityWeights;
		double total = 0.0;
		for (double w : weights) {
			total += Math.max(0.0, w);
		}
		if (total <= 0.0) {
			return Quality.PLAIN;
		}
		double roll = random.nextDouble() * total;
		for (int i = 0; i < weights.length; i++) {
			roll -= Math.max(0.0, weights[i]);
			if (roll < 0.0) {
				return Quality.values()[Math.min(i, Quality.MASTERWORK.ordinal())];
			}
		}
		return Quality.PLAIN;
	}

	public static ItemStack stampFound(final ItemStack stack, final RandomSource random) {
		if (stack.isEmpty() || !GearInfo.kind(stack).hasQuality() || stack.has(JourneymanComponents.QUALITY)) {
			return stack;
		}
		stack.set(JourneymanComponents.QUALITY, new GearQuality(rollLootTier(random), "", null, false, 0.0F));
		return stack;
	}

	public static ItemStack stamp(final ServerPlayer player, final ItemStack crafted) {
		if (crafted.isEmpty() || !GearInfo.kind(crafted).hasQuality() || crafted.has(JourneymanComponents.QUALITY)) {
			return crafted;
		}
		float bonus = (float) com.aura.lamplight.journeyman.skill.Skills.stat(player, com.aura.lamplight.journeyman.tree.Stat.MAKER_DURABILITY_PCT);
		UUID id = player.getUUID();
		crafted.set(JourneymanComponents.QUALITY, new GearQuality(craftTier(player), player.getPlainTextName(), id, false, bonus));
		return crafted;
	}
}
