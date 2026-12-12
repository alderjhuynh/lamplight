package com.aura.lamplight.journeyman.mana;

import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

public final class ManaSources {
	private ManaSources() {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!JourneymanConfig.get().enabled) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.isSprinting() && !player.isSpectator()) {
					double perSecond = Skills.stat(player, Stat.MANA_ON_SPRINT);
					if (perSecond > 0.0) {
						FolioManaHandler.restore(player, perSecond / 20.0);
					}
				}
			}
		});
	}

	public static void onKill(final ServerPlayer player) {
		double amount = Skills.stat(player, Stat.MANA_ON_KILL);
		if (amount > 0.0) {
			FolioManaHandler.restore(player, amount);
		}
	}

	public static void onCombo(final ServerPlayer player) {
		double amount = Skills.stat(player, Stat.MANA_ON_COMBO);
		if (amount > 0.0) {
			FolioManaHandler.restore(player, amount);
		}
	}
}
