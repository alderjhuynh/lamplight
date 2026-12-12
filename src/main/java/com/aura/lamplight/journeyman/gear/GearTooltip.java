package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class GearTooltip {
	private static volatile BooleanSupplier altDown = () -> false;

	private GearTooltip() {
	}

	public static void setAltSupplier(final BooleanSupplier supplier) {
		altDown = supplier;
	}

	public static List<Component> lines(final ItemStack stack, final @Nullable Player player) {
		List<Component> out = new ArrayList<>();
		GearKind kind = GearInfo.kind(stack);
		if (kind == GearKind.NONE) {
			return out;
		}
		boolean expanded = altDown.getAsBoolean();
		boolean hidden = false;

		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		if (quality != null) {
			Component tier = Component.translatable(quality.tier().translationKey()).withStyle(quality.tier().color());
			if (quality.hasMaker()) {
				out.add(Component.translatable("journeyman.tooltip.quality_maker", tier, quality.maker()).withStyle(ChatFormatting.GRAY));
			} else {
				out.add(Component.translatable("journeyman.tooltip.quality", tier).withStyle(ChatFormatting.GRAY));
			}
			if (expanded) {
				JourneymanConfig c = JourneymanConfig.get();
				int i = quality.tier().ordinal();
				out.add(Component.translatable("journeyman.tooltip.quality_detail",
					percent(c.quality(i)), percent(c.qualityDurability(i) + quality.bonusDurability())).withStyle(ChatFormatting.DARK_GRAY));
				if (quality.refined()) {
					out.add(Component.translatable("journeyman.tooltip.refined").withStyle(ChatFormatting.DARK_GRAY));
				}
			} else {
				hidden = true;
			}
		}

		if (kind == GearKind.ARMOR) {
			double weight = GearInfo.armorPieceWeight(stack);
			Component cls = Component.translatable(GearInfo.weightClass(stack) == WeightClass.HEAVY
				? "journeyman.tooltip.heavy" : "journeyman.tooltip.light");
			out.add(Component.translatable("journeyman.tooltip.weight", String.format("%.1f", weight), cls).withStyle(ChatFormatting.DARK_GRAY));
		} else if (kind == GearKind.WEAPON) {
			out.add(Component.translatable(GearInfo.weightClass(stack) == WeightClass.HEAVY
				? "journeyman.tooltip.heavy_weapon" : "journeyman.tooltip.light_weapon").withStyle(ChatFormatting.DARK_GRAY));
		}

		GearRequirements.Requirement req = GearRequirements.of(stack);
		if (req != null) {
			int have = player == null ? 0 : Skills.attributePoints(player, req.attr());
			boolean met = have >= req.points();
			out.add(Component.translatable("journeyman.tooltip.requires", Component.translatable(req.attr().translationKey()), req.points())
				.withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED));
			if (!met && expanded) {
				out.add(Component.translatable("journeyman.tooltip.penalty",
					percent(-GearRequirements.penalty(have, req.points()))).withStyle(ChatFormatting.RED));
			} else if (!met) {
				hidden = true;
			}
		}

		if (hidden) {
			out.add(Component.translatable("journeyman.tooltip.alt_hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		}
		return out;
	}

	private static String percent(final double v) {
		return (v >= 0 ? "+" : "") + Math.round(v * 100.0) + "%";
	}
}
