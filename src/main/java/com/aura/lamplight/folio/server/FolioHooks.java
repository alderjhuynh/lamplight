package com.aura.lamplight.folio.server;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class FolioHooks {
	public interface ManaScaler {
		double costScale(Player player);

		double regenRate(Player player, boolean inCombat, double rate, double outOfCombatRate);
	}

	public interface SpellScaler {
		double cooldownScale(Player player);

		double statusDurationScale(@Nullable Entity source);

		int bonusStacks(@Nullable Entity source);
	}

	private static final ManaScaler NO_MANA = new ManaScaler() {
		@Override
		public double costScale(final Player player) {
			return 1.0D;
		}

		@Override
		public double regenRate(final Player player, final boolean inCombat, final double rate, final double outOfCombatRate) {
			return rate;
		}
	};

	private static final SpellScaler NO_SPELL = new SpellScaler() {
		@Override
		public double cooldownScale(final Player player) {
			return 1.0D;
		}

		@Override
		public double statusDurationScale(final @Nullable Entity source) {
			return 1.0D;
		}

		@Override
		public int bonusStacks(final @Nullable Entity source) {
			return 0;
		}
	};

	private static volatile ManaScaler mana = NO_MANA;
	private static volatile SpellScaler spell = NO_SPELL;

	private FolioHooks() {
	}

	public static void setManaScaler(final ManaScaler scaler) {
		mana = scaler;
	}

	public static void setSpellScaler(final SpellScaler scaler) {
		spell = scaler;
	}

	public static ManaScaler mana() {
		return mana;
	}

	public static SpellScaler spell() {
		return spell;
	}
}
