package com.aura.lamplight.journeyman.mana;

import com.aura.lamplight.folio.server.FolioHooks;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.stats.StatSheet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class ManaHooks {
	private ManaHooks() {
	}

	public static void initialize() {
		FolioHooks.setManaScaler(new FolioHooks.ManaScaler() {
			@Override
			public double costScale(final Player player) {
				return JourneymanConfig.get().enabled ? StatSheet.manaCostScale(player) : 1.0D;
			}

			@Override
			public double regenRate(final Player player, final boolean inCombat, final double rate, final double outOfCombatRate) {
				if (!JourneymanConfig.get().enabled) {
					return rate;
				}
				double result = rate;
				if (inCombat) {
					result += outOfCombatRate * StatSheet.combatRegenBonus(player);
					if (StatSheet.combatRegenDoubled(player)) {
						result *= 2.0D;
					}
				}
				return result * StatSheet.manaRegenMultiplier(player);
			}
		});

		FolioHooks.setSpellScaler(new FolioHooks.SpellScaler() {
			@Override
			public double cooldownScale(final Player player) {
				return JourneymanConfig.get().enabled ? StatSheet.spellCooldownScale(player) : 1.0D;
			}

			@Override
			public double statusDurationScale(final @Nullable Entity source) {
				return JourneymanConfig.get().enabled && source instanceof Player p ? StatSheet.statusDurationScale(p) : 1.0D;
			}

			@Override
			public int bonusStacks(final @Nullable Entity source) {
				return JourneymanConfig.get().enabled && source instanceof Player p
					? StatSheet.rollBonusStacks(p, p.getRandom()) : 0;
			}
		});
	}
}
