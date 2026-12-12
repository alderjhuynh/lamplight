package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.Skills;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class GearRequirements {
	private static final int[] TIER_POINTS = {0, 1, 3, 5, 9, 14};

	private GearRequirements() {
	}

	public record Requirement(Attr attr, int points) {
	}

	public static @Nullable Requirement of(final ItemStack stack) {
		GearKind kind = GearInfo.kind(stack);
		if (kind != GearKind.ARMOR && kind != GearKind.WEAPON && kind != GearKind.RANGED) {
			return null;
		}
		int tier = Math.max(0, Math.min(TIER_POINTS.length - 1, GearInfo.materialTier(stack)));
		double points = TIER_POINTS[tier];
		if (points <= 0) {
			return null;
		}
		Attr attr;
		if (kind == GearKind.ARMOR) {
			attr = GearInfo.weightClass(stack) == WeightClass.HEAVY ? Attr.CONSTITUTION : Attr.DEXTERITY;
			EquipmentSlot slot = GearInfo.armorSlot(stack);
			points *= slot == null ? 1.0 : switch (slot) {
				case CHEST -> 1.0;
				case LEGS -> 0.85;
				case HEAD -> 0.7;
				default -> 0.6;
			};
		} else if (kind == GearKind.RANGED) {
			attr = Attr.DEXTERITY;
		} else {
			attr = GearInfo.weightClass(stack) == WeightClass.HEAVY ? Attr.STRENGTH : Attr.DEXTERITY;
		}
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		int tierIndex = quality == null ? Quality.PLAIN.ordinal() : quality.tier().ordinal();
		points *= JourneymanConfig.get().qualityRequirement(tierIndex);
		int rounded = (int) Math.round(points);
		return rounded <= 0 ? null : new Requirement(attr, rounded);
	}

	public static double penalty(final int have, final int required) {
		if (have >= required) {
			return 0.0;
		}
		JourneymanConfig c = JourneymanConfig.get();
		double scale = c.requirementPenaltyScaleBase + c.requirementPenaltyScalePerReq * required;
		double x = (required - have) / scale;
		return c.requirementPenaltyMax * (1.0 - Math.exp(-x * x));
	}

	public static double penalty(final Player player, final ItemStack stack) {
		Requirement req = of(stack);
		if (req == null) {
			return 0.0;
		}
		return penalty(Skills.attributePoints(player, req.attr()), req.points());
	}
}
