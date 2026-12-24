package com.aura.lamplight.journeyman;

import com.aura.lamplight.arcanum.server.ShieldCooldowns;
import com.aura.lamplight.journeyman.ability.AbilityManager;
import com.aura.lamplight.journeyman.combat.RangedHooks;
import com.aura.lamplight.journeyman.command.JourneymanCommand;
import com.aura.lamplight.journeyman.gather.GatherBonuses;
import com.aura.lamplight.journeyman.gather.SteadySwing;
import com.aura.lamplight.journeyman.gear.JourneymanComponents;
import com.aura.lamplight.journeyman.hud.SkillBars;
import com.aura.lamplight.journeyman.mana.ManaHooks;
import com.aura.lamplight.journeyman.mana.ManaPotion;
import com.aura.lamplight.journeyman.mana.ManaSources;
import com.aura.lamplight.journeyman.net.JourneymanPackets;
import com.aura.lamplight.journeyman.skill.SkillAttachments;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.stats.StatSheet;
import com.aura.lamplight.journeyman.workstation.WorkstationUsers;
import com.aura.lamplight.journeyman.xp.MobOrigin;
import com.aura.lamplight.journeyman.xp.PlacedBlocks;
import com.aura.lamplight.journeyman.xp.XpHooks;

public final class JourneymanInit {
	private static boolean initialized;

	private JourneymanInit() {
	}

	public static void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;

		SkillAttachments.initialize();
		JourneymanComponents.initialize();
		MobOrigin.initialize();
		PlacedBlocks.initialize();
		WorkstationUsers.initialize();

		JourneymanPackets.initialize();
		SkillManager.initialize();
		XpHooks.initialize();
		GatherBonuses.initialize();
		SteadySwing.initialize();
		ManaSources.initialize();
		ManaPotion.initialize();
		AbilityManager.initialize();
		RangedHooks.initialize();
		SkillBars.initialize();

		ManaHooks.initialize();
		ShieldCooldowns.cooldownScale = player ->
			JourneymanConfig.get().enabled ? StatSheet.shieldCooldownScale(player) : 1.0D;

		JourneymanCommand.initialize();

		Journeyman.LOGGER.info("Journeyman initialized");
	}
}
