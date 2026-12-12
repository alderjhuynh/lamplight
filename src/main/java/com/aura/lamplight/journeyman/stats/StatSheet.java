package com.aura.lamplight.journeyman.stats;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.ArmorClass;
import com.aura.lamplight.journeyman.gear.GearLoad;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

public final class StatSheet {
	private StatSheet() {
	}

	private static JourneymanConfig c() {
		return JourneymanConfig.get();
	}

	private static double eff(final Player p, final Attr a) {
		return Skills.effective(p, a);
	}

	private static double s(final Player p, final Stat stat) {
		return Skills.stat(p, stat);
	}

	public static ArmorClass armorClass(final Player p) {
		return GearLoad.cached(p).armorClass();
	}

	public static boolean atLeast(final Player p, final Attr attr, final int threshold) {
		return Skills.attributePoints(p, attr) >= threshold;
	}

	public static double maxManaBonus(final Player p) {
		return eff(p, Attr.INTELLIGENCE) * c().intMaxMana + s(p, Stat.MAX_MANA_FLAT);
	}

	public static double manaRegenMultiplier(final Player p) {
		double m = 1.0 + eff(p, Attr.INTELLIGENCE) * c().intManaRegenPct + s(p, Stat.MANA_REGEN_PCT);
		ArmorClass cls = armorClass(p);
		if (cls == ArmorClass.LIGHT) {
			m += s(p, Stat.LIGHTARMOR_MANA_REGEN_PCT) + c().lightGearManaRegenBonus;
		} else if (cls == ArmorClass.HEAVY) {
			m += s(p, Stat.HEAVYARMOR_MANA_REGEN_PCT) - c().heavyGearRegenPenalty;
		}
		return Math.max(0.05, m) * GearLoad.cached(p).regenFactor();
	}

	public static double combatRegenBonus(final Player p) {
		return Math.max(0.0, s(p, Stat.COMBAT_MANA_REGEN_PCT));
	}

	public static boolean combatRegenDoubled(final Player p) {
		return atLeast(p, Attr.INTELLIGENCE, c().thresholdLow);
	}

	public static double manaCostScale(final Player p) {
		double efficiency = Math.min(c().capManaEfficiency, eff(p, Attr.INTELLIGENCE) * c().intManaEfficiencyPct + s(p, Stat.MANA_EFFICIENCY_PCT));
		return Mth.clamp(1.0 - efficiency + s(p, Stat.MANA_COST_PCT), 0.1, 3.0);
	}

	public static double spellCooldownScale(final Player p) {
		double reduction = eff(p, Attr.INTELLIGENCE) * c().intSpellCooldownPct + s(p, Stat.SPELL_COOLDOWN_PCT);
		if (armorClass(p) == ArmorClass.LIGHT) {
			reduction += s(p, Stat.LIGHTARMOR_SPELL_COOLDOWN_PCT);
		}
		return 1.0 - Math.min(c().capCooldownReduction, Math.max(0.0, reduction));
	}

	public static double statusDurationScale(final Player p) {
		return Math.max(0.1, 1.0 + eff(p, Attr.INTELLIGENCE) * c().intStatusScalingPct + s(p, Stat.STATUS_DURATION_PCT));
	}

	public static int rollBonusStacks(final Player p, final RandomSource random) {
		double chance = eff(p, Attr.INTELLIGENCE) * c().intStatusScalingPct * 0.5;
		return random.nextDouble() < chance ? 1 : 0;
	}

	public static double spellDamageMultiplier(final Player p) {
		double m = 1.0 + s(p, Stat.SPELL_DAMAGE_PCT);
		if (armorClass(p) == ArmorClass.HEAVY) {
			m += s(p, Stat.HEAVYARMOR_SPELL_DAMAGE_PCT);
		}
		return Math.max(0.1, m);
	}

	public static double potionDurationScale(final Player p) {
		return Math.max(0.1, 1.0 + eff(p, Attr.INTELLIGENCE) * c().intPotionPct + s(p, Stat.POTION_DURATION_PCT));
	}

	public static double potionPotencyChance(final Player p) {
		return Math.max(0.0, eff(p, Attr.INTELLIGENCE) * c().intPotionPct * 0.5 + s(p, Stat.POTION_POTENCY_CHANCE));
	}

	public static double enchantQualityChance(final Player p) {
		return Math.max(0.0, eff(p, Attr.INTELLIGENCE) * c().intEnchantQualityPct + s(p, Stat.ENCHANT_QUALITY_CHANCE));
	}

	public static double enchantCostScale(final Player p) {
		return 1.0 - Mth.clamp(s(p, Stat.ENCHANT_COST_REDUCTION), 0.0, 0.6);
	}

	public static double meleeDamageMultiplier(final Player p) {
		return 1.0 + eff(p, Attr.STRENGTH) * c().strMeleeDamagePct + s(p, Stat.MELEE_DAMAGE_PCT);
	}

	public static double heavyDamageMultiplier(final Player p) {
		return 1.0 + eff(p, Attr.STRENGTH) * c().strHeavyDamagePct + s(p, Stat.HEAVY_DAMAGE_PCT);
	}

	public static double armorPenetration(final Player p) {
		double pen = s(p, Stat.ARMOR_PEN_PCT);
		if (atLeast(p, Attr.STRENGTH, c().thresholdLow)) {
			pen += 0.10;
		}
		return Mth.clamp(pen, 0.0, 0.8);
	}

	public static double gatherSpeedBase(final Player p) {
		return eff(p, Attr.STRENGTH) * c().strGatherSpeedPct;
	}

	public static double shieldCooldownScale(final Player p) {
		return 1.0 - Mth.clamp(eff(p, Attr.STRENGTH) * c().strShieldCooldownPct + s(p, Stat.SHIELD_COOLDOWN_PCT), 0.0, 0.6);
	}

	public static double maxHealthBonus(final Player p) {
		return eff(p, Attr.CONSTITUTION) * c().conMaxHealth + s(p, Stat.MAX_HEALTH_FLAT);
	}

	private static double heavyResist(final Player p) {
		return armorClass(p) == ArmorClass.HEAVY ? s(p, Stat.HEAVYARMOR_RESIST_PCT) : 0.0;
	}

	public static double physicalResistance(final Player p) {
		return Mth.clamp(eff(p, Attr.CONSTITUTION) * c().conPhysicalResistPct + heavyResist(p), 0.0, c().capResistance);
	}

	public static double magicalResistance(final Player p) {
		return Mth.clamp(eff(p, Attr.CONSTITUTION) * c().conMagicalResistPct + heavyResist(p), 0.0, c().capResistance);
	}

	public static double healingMultiplier(final Player p) {
		return 1.0 + eff(p, Attr.CONSTITUTION) * c().conHealingPct;
	}

	public static double harmfulEffectScale(final Player p) {
		return 1.0 - Mth.clamp(eff(p, Attr.CONSTITUTION) * c().conStatusResistPct + s(p, Stat.STATUS_RESIST_PCT), 0.0, 0.6);
	}

	public static double hungerScale(final Player p) {
		return 1.0 - Mth.clamp(eff(p, Attr.CONSTITUTION) * c().conHungerPct, 0.0, 0.4);
	}

	public static double lowHealthResistance(final Player p) {
		return atLeast(p, Attr.CONSTITUTION, c().thresholdLow) && p.getHealth() < p.getMaxHealth() * 0.3F ? 0.15 : 0.0;
	}

	public static boolean hasSecondWind(final Player p) {
		return atLeast(p, Attr.CONSTITUTION, c().thresholdHigh);
	}

	public static double lightDamageMultiplier(final Player p) {
		return 1.0 + eff(p, Attr.DEXTERITY) * c().dexLightDamagePct + s(p, Stat.LIGHT_DAMAGE_PCT);
	}

	public static double attackSpeedBonus(final Player p, final boolean lightWeapon) {
		double b = eff(p, Attr.DEXTERITY) * c().dexAttackSpeedPct + s(p, Stat.ATTACK_SPEED_PCT);
		if (lightWeapon) {
			b += s(p, Stat.LIGHT_ATTACK_SPEED_PCT);
		}
		return b;
	}

	public static double rangedDamageMultiplier(final Player p) {
		return 1.0 + eff(p, Attr.DEXTERITY) * c().dexBowDamagePct + s(p, Stat.RANGED_DAMAGE_PCT);
	}

	public static double drawSpeedMultiplier(final Player p) {
		return Math.max(0.2, 1.0 + eff(p, Attr.DEXTERITY) * c().dexDrawSpeedPct + s(p, Stat.DRAW_SPEED_PCT));
	}

	public static double moveSpeedBonus(final Player p) {
		double b = eff(p, Attr.DEXTERITY) * c().dexMoveSpeedPct + s(p, Stat.MOVE_SPEED_PCT);
		if (armorClass(p) == ArmorClass.LIGHT) {
			b += s(p, Stat.LIGHTARMOR_MOVE_PCT);
		}
		return Math.min(c().capMoveSpeed, b);
	}

	public static double critChance(final Player p, final boolean lightWeapon) {
		double chance = eff(p, Attr.DEXTERITY) * c().dexCritChance;
		if (lightWeapon) {
			chance += s(p, Stat.LIGHT_CRIT_CHANCE);
		}
		return Mth.clamp(chance, 0.0, c().capCrit);
	}

	public static double critDamageMultiplier(final Player p) {
		double m = 1.5 + s(p, Stat.CRIT_DAMAGE_PCT);
		if (atLeast(p, Attr.DEXTERITY, c().thresholdHigh)) {
			m += 0.25;
		}
		return m;
	}

	public static double dodgeChance(final Player p) {
		double d = eff(p, Attr.DEXTERITY) * c().dexDodgeChance + s(p, Stat.DODGE_CHANCE);
		if (armorClass(p) == ArmorClass.LIGHT) {
			d += s(p, Stat.LIGHTARMOR_DODGE);
		}
		return Mth.clamp(d, 0.0, c().capDodge);
	}

	public static double fallDamageMultiplier(final Player p) {
		return 1.0 - Mth.clamp(eff(p, Attr.DEXTERITY) * c().dexFallReductionPct, 0.0, 0.7);
	}

	public static boolean hasEchoStrike(final Player p) {
		return atLeast(p, Attr.DEXTERITY, c().thresholdLow);
	}
}
