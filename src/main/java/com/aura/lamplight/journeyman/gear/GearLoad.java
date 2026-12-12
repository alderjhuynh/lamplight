package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class GearLoad {
	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private GearLoad() {
	}

	public record Loadout(double load, double capacity, ArmorClass armorClass, double overloadPenalty, int worn) {
		public double movementFactor() {
			return 1.0 - overloadPenalty * JourneymanConfig.get().overloadMoveFactor;
		}

		public double regenFactor() {
			return 1.0 - overloadPenalty * JourneymanConfig.get().overloadRegenFactor;
		}
	}

	private record Cached(int tick, int slotsHash, Loadout loadout) {
	}

	private static final java.util.Map<java.util.UUID, Cached> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

	public static void forget(final java.util.UUID id) {
		CACHE.remove(id);
	}

	public static Loadout cached(final Player player) {
		int tick = player.tickCount;
		int hash = 17;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			hash = hash * 31 + System.identityHashCode(player.getItemBySlot(slot).getItem());
		}
		Cached c = CACHE.get(player.getUUID());
		if (c != null && c.tick == tick && c.slotsHash == hash) {
			return c.loadout;
		}
		Loadout fresh = analyze(player);
		CACHE.put(player.getUUID(), new Cached(tick, hash, fresh));
		return fresh;
	}

	public static Loadout analyze(final Player player) {
		double load = 0.0;
		int worn = 0;
		int light = 0;
		int heavy = 0;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = player.getItemBySlot(slot);
			double weight = GearInfo.armorPieceWeight(stack);
			if (weight <= 0.0) {
				continue;
			}
			worn++;
			load += weight;
			if (GearInfo.weightClass(stack) == WeightClass.HEAVY) {
				heavy++;
			} else {
				light++;
			}
		}
		ArmorClass armorClass = worn == 0 ? ArmorClass.NONE
			: heavy >= worn * 0.75 ? ArmorClass.HEAVY
			: light >= worn * 0.75 ? ArmorClass.LIGHT
			: ArmorClass.MIXED;

		double capacity = capacity(player, armorClass);
		double over = Math.max(0.0, load / capacity - 1.0);
		JourneymanConfig c = JourneymanConfig.get();
		double penalty = Math.min(c.overloadMaxPenalty, 1.0 - Math.exp(-c.overloadSharpness * over));
		double reduction = Math.min(0.7, Math.max(0.0, Skills.stat(player, Stat.LOAD_PENALTY_REDUCTION)));
		return new Loadout(load, capacity, armorClass, penalty * (1.0 - reduction), worn);
	}

	public static double capacity(final Player player, final ArmorClass armorClass) {
		JourneymanConfig c = JourneymanConfig.get();
		double capacity = c.loadBase
			+ Skills.effective(player, Attr.STRENGTH) * c.strLoadCapacity
			+ Skills.effective(player, Attr.CONSTITUTION) * c.conLoadCapacity;
		if (armorClass == ArmorClass.LIGHT) {
			capacity += Skills.stat(player, Stat.LIGHT_LOAD_CAPACITY);
		} else if (armorClass == ArmorClass.HEAVY) {
			capacity += Skills.stat(player, Stat.HEAVY_LOAD_CAPACITY);
		}
		return Math.max(1.0, capacity);
	}
}
