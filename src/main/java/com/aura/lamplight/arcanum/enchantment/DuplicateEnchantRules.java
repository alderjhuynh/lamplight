package com.aura.lamplight.arcanum.enchantment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DuplicateEnchantRules {
	private DuplicateEnchantRules() {}

	public static <E> Set<E> conflicts(final Set<E> candidate, final Set<E> wornElsewhere) {
		Set<E> result = new LinkedHashSet<>();
		if (candidate == null || candidate.isEmpty() || wornElsewhere == null || wornElsewhere.isEmpty()) {
			return result;
		}
		for (E enchantment : candidate) {
			if (wornElsewhere.contains(enchantment)) {
				result.add(enchantment);
			}
		}
		return result;
	}

	public static <E> Map<E, List<Integer>> findDuplicates(final List<? extends Set<E>> enchantsBySlot) {
		Map<E, List<Integer>> losers = new LinkedHashMap<>();
		if (enchantsBySlot == null) {
			return losers;
		}
		Map<E, Integer> firstSeenAt = new HashMap<>();
		for (int slot = 0; slot < enchantsBySlot.size(); slot++) {
			Set<E> enchants = enchantsBySlot.get(slot);
			if (enchants == null || enchants.isEmpty()) {
				continue;
			}
			for (E enchantment : enchants) {
				if (firstSeenAt.putIfAbsent(enchantment, slot) != null) {
					losers.computeIfAbsent(enchantment, k -> new ArrayList<>()).add(slot);
				}
			}
		}
		return losers;
	}

	public static <E> Set<Integer> slotsToPop(final List<? extends Set<E>> enchantsBySlot) {
		Set<Integer> pop = new LinkedHashSet<>();
		for (List<Integer> indexes : findDuplicates(enchantsBySlot).values()) {
			pop.addAll(indexes);
		}
		return pop;
	}
}
