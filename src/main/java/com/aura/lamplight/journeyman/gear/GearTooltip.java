package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

public final class GearTooltip {
	private static volatile BooleanSupplier altDown = () -> false;

	private GearTooltip() {
	}

	public static void setAltSupplier(final BooleanSupplier supplier) {
		altDown = supplier;
	}

	public static boolean isAltDown() {
		return altDown.getAsBoolean();
	}

	public static List<Component> statLines(final ItemStack stack, final @Nullable Player player) {
		List<Component> body = new ArrayList<>();
		GearKind kind = GearInfo.kind(stack);
		if (kind == GearKind.NONE) {
			return body;
		}

		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		if (quality != null) {
			JourneymanConfig c = JourneymanConfig.get();
			int i = quality.tier().ordinal();
			double stats = c.quality(i);
			double durability = c.qualityDurability(i) + quality.bonusDurability();
			if (Math.round(stats * 100.0) != 0) {
				body.add(signed("journeyman.tooltip.stat_bonus", stats));
			}
			if (Math.round(durability * 100.0) != 0) {
				body.add(signed("journeyman.tooltip.durability_bonus", durability));
			}
			if (quality.refined()) {
				body.add(Component.translatable("journeyman.tooltip.refined").withStyle(ChatFormatting.GRAY));
			}
		}

		if (kind == GearKind.ARMOR) {
			double weight = GearInfo.armorPieceWeight(stack);
			Component cls = Component.translatable(GearInfo.weightClass(stack) == WeightClass.HEAVY
				? "journeyman.tooltip.heavy" : "journeyman.tooltip.light");
			body.add(base(Component.translatable("journeyman.tooltip.weight", String.format(Locale.ROOT, "%.1f", weight), cls)));
		} else if (kind == GearKind.WEAPON) {
			body.add(base(Component.translatable(GearInfo.weightClass(stack) == WeightClass.HEAVY
				? "journeyman.tooltip.heavy_weapon" : "journeyman.tooltip.light_weapon")));
		}

		GearRequirements.Requirement req = GearRequirements.of(stack);
		if (req != null) {
			int have = player == null ? 0 : Skills.attributePoints(player, req.attr());
			boolean met = have >= req.points();
			body.add(Component.translatable("journeyman.tooltip.requires", Component.translatable(req.attr().translationKey()), req.points())
				.withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED));
			if (!met) {
				body.add(Component.translatable("journeyman.tooltip.penalty",
					percent(-GearRequirements.penalty(have, req.points()))).withStyle(ChatFormatting.RED));
			}
		}

		if (body.isEmpty()) {
			return body;
		}
		List<Component> out = new ArrayList<>(body.size() + 1);
		out.add(Component.translatable("journeyman.tooltip.header").withStyle(ChatFormatting.GRAY));
		out.addAll(body);
		return out;
	}

	public static Component altHint() {
		return Component.translatable("journeyman.tooltip.alt_hint").withStyle(ChatFormatting.DARK_GRAY);
	}

	private static Component signed(final String key, final double fraction) {
		return Component.translatable(key, percent(fraction)).withStyle(fraction >= 0 ? ChatFormatting.BLUE : ChatFormatting.RED);
	}

	private static Component base(final Component line) {
		return Component.literal(" ").append(line).withStyle(ChatFormatting.DARK_GREEN);
	}

	public static Component withQualityPrefix(final ItemStack stack, final Component name) {
		if (stack.isEmpty() || !GearInfo.kind(stack).hasQuality()) {
			return name;
		}
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		if (quality == null) {
			return name;
		}
		return Component.empty()
			.append(Component.translatable(quality.tier().translationKey()).withStyle(quality.tier().color()))
			.append(CommonComponents.SPACE)
			.append(name);
	}

	public static @Nullable Component makerLine(final ItemStack stack) {
		if (stack.isEmpty() || !GearInfo.kind(stack).hasQuality()) {
			return null;
		}
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		if (quality == null || !quality.hasMaker()) {
			return null;
		}
		return Component.translatable("journeyman.tooltip.maker", quality.maker()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
	}

	private static String percent(final double v) {
		return (v >= 0 ? "+" : "") + Math.round(v * 100.0) + "%";
	}
}
