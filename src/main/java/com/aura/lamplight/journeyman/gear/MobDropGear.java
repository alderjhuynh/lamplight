package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.RemovedEnchantments;
import com.aura.lamplight.arcanum.enchantment.SlotType;
import com.aura.lamplight.journeyman.JourneymanConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

public final class MobDropGear {
	private MobDropGear() {
	}

	public static void prepare(final ItemStack stack, final RandomSource random) {
		if (stack.isEmpty()) {
			return;
		}
		yourHonorSheWasEighteen(stack, random);
		JourneymanConfig config = JourneymanConfig.get();
		if (config.enabled && config.qualityOnLoot) {
			QualityMastery.stampFound(stack, random);
		}
	}
	
	// dude what the fuck am I even doing
	private static void yourHonorSheWasEighteen(final ItemStack stack, final RandomSource random) {
		List<SlotType> slots = ArcanumEnchantmentHelper.getSlotsForItem(stack);
		ItemEnchantments current = ArcanumEnchantmentHelper.getEnchantments(stack);
		if (slots.isEmpty() || current.isEmpty()) {
			return;
		}
		List<Holder<Enchantment>> candidates = new ArrayList<>(current.keySet());
		Util.shuffle(candidates, random);
		List<Holder<Enchantment>> kept = new ArrayList<>();
		ItemEnchantments.Mutable legal = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		for (Holder<Enchantment> holder : candidates) {
			boolean fits = !RemovedEnchantments.isRemoved(holder)
				&& SlotType.forEnchantment(holder).map(slots::contains).orElse(false)
				&& holder.value().isSupportedItem(stack)
				&& kept.stream().allMatch(other -> ArcanumEnchantmentHelper.areCompatibleSlotOnly(other, holder));
			if (fits) {
				kept.add(holder);
				legal.set(holder, current.getLevel(holder));
			}
		}
		if (kept.size() != candidates.size()) {
			stack.set(DataComponents.ENCHANTMENTS, legal.toImmutable());
		}
	}
}
