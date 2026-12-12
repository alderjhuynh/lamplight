package com.aura.lamplight.journeyman.client;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Attr;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AttributeBonuses {
	private AttributeBonuses() {
	}

	public static List<Component> lines(final Attr attr, final int points) {
		JourneymanConfig c = JourneymanConfig.get();
		double e = Attr.effective(points, c.attributeSoftCap);
		List<Component> out = new ArrayList<>();
		switch (attr) {
			case INTELLIGENCE -> {
				flat(out, "max_mana", e * c.intMaxMana);
				pct(out, "mana_regen", e * c.intManaRegenPct);
				pct(out, "mana_efficiency", Math.min(c.capManaEfficiency, e * c.intManaEfficiencyPct));
				pct(out, "spell_cooldown", -e * c.intSpellCooldownPct);
				pct(out, "status_power", e * c.intStatusScalingPct);
				pct(out, "potion_duration", e * c.intPotionPct);
				pct(out, "enchant_quality", e * c.intEnchantQualityPct);
			}
			case STRENGTH -> {
				pct(out, "melee_damage", e * c.strMeleeDamagePct);
				pct(out, "heavy_damage", e * c.strHeavyDamagePct);
				pct(out, "gather_speed", e * c.strGatherSpeedPct);
				pct(out, "shield_cooldown", -Math.min(0.6, e * c.strShieldCooldownPct));
				flat(out, "load", e * c.strLoadCapacity);
			}
			case CONSTITUTION -> {
				flat(out, "health", e * c.conMaxHealth);
				pct(out, "physical_resist", Math.min(c.capResistance, e * c.conPhysicalResistPct));
				pct(out, "magical_resist", Math.min(c.capResistance, e * c.conMagicalResistPct));
				pct(out, "healing", e * c.conHealingPct);
				pct(out, "status_resist", Math.min(0.6, e * c.conStatusResistPct));
				pct(out, "hunger", -Math.min(0.4, e * c.conHungerPct));
				flat(out, "load", e * c.conLoadCapacity);
			}
			case DEXTERITY -> {
				pct(out, "light_damage", e * c.dexLightDamagePct);
				pct(out, "attack_speed", e * c.dexAttackSpeedPct);
				pct(out, "bow_damage", e * c.dexBowDamagePct);
				pct(out, "draw_speed", e * c.dexDrawSpeedPct);
				pct(out, "move_speed", e * c.dexMoveSpeedPct);
				pct(out, "crit_chance", e * c.dexCritChance);
				pct(out, "dodge_chance", e * c.dexDodgeChance);
				pct(out, "fall_damage", -e * c.dexFallReductionPct);
			}
		}
		return out;
	}

	private static void flat(final List<Component> out, final String key, final double value) {
		out.add(Component.translatable("journeyman.stat." + key, signed(value, 1, "")));
	}

	private static void pct(final List<Component> out, final String key, final double fraction) {
		out.add(Component.translatable("journeyman.stat." + key, signed(fraction * 100.0, 1, "%")));
	}

	private static String signed(final double value, final int decimals, final String suffix) {
		double v = Math.abs(value) < 0.05 ? 0.0 : value;
		return String.format(Locale.ROOT, "%+." + decimals + "f", v).replace("-0.0", "0.0") + suffix;
	}
}
