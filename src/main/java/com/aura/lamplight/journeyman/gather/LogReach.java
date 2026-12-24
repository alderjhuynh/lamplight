package com.aura.lamplight.journeyman.gather;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;

/** Sharp Edge's extra reach, which only counts while an axe is held and only against logs. */
public final class LogReach {
	private LogReach() {
	}

	public static double bonus(final Player player) {
		if (!JourneymanConfig.get().enabled || !player.getMainHandItem().is(ItemTags.AXES)) {
			return 0.0;
		}
		return Skills.stat(player, Stat.LOG_REACH_FLAT);
	}
}
