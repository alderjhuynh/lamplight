package com.aura.lamplight.almanac.crop;

import com.aura.lamplight.almanac.Season;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class CropTooltip {

	private CropTooltip() {
	}

	public static List<Component> linesFor(final ItemStack stack) {
		if (!(stack.getItem() instanceof BlockItem blockItem)) {
			return List.of();
		}
		final float[] profile = CropSeasons.profile(blockItem.getBlock());
		if (profile == null) {
			return List.of();
		}

		final List<Season> best = new ArrayList<>(4);
		final List<Season> slow = new ArrayList<>(4);
		for (final Season season : Season.VALUES) {
			(CropSeasons.thrivesIn(profile, season) ? best : slow).add(season);
		}

		final List<Component> lines = new ArrayList<>(2);
		if (!best.isEmpty()) {
			lines.add(Component.translatable("tooltip.lamplight.almanac.grows_best", seasonList(best))
					.withStyle(ChatFormatting.GRAY));
		}
		if (!slow.isEmpty()) {
			lines.add(Component.translatable("tooltip.lamplight.almanac.grows_slowly", seasonList(slow))
					.withStyle(ChatFormatting.DARK_GRAY));
		}
		return lines;
	}

	/** "Spring, Summer": plain text, each season name in its own colour. */
	private static Component seasonList(final List<Season> seasons) {
		final MutableComponent list = Component.empty();
		for (int i = 0; i < seasons.size(); i++) {
			if (i > 0) {
				list.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
			}
			list.append(seasons.get(i).displayName());
		}
		return list;
	}
}
