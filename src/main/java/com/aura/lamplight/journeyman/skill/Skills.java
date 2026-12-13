package com.aura.lamplight.journeyman.skill;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.AbilityId;
import com.aura.lamplight.journeyman.tree.AbilityTree;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.world.entity.player.Player;

public final class Skills {
	private static volatile LevelCurve curve;
	private static volatile JourneymanConfig curveFor;

	private Skills() {
	}

	public static LevelCurve curve() {
		JourneymanConfig config = JourneymanConfig.get();
		LevelCurve local = curve;
		if (local == null || curveFor != config) {
			local = LevelCurve.from(config);
			curve = local;
			curveFor = config;
		}
		return local;
	}

	public static SkillProgress progress(final Player player) {
		SkillProgress p = player.getAttached(SkillAttachments.PROGRESS);
		return p == null ? SkillProgress.EMPTY : p;
	}

	public static SkillNodes nodes(final Player player) {
		SkillNodes n = player.getAttached(SkillAttachments.NODES);
		return n == null ? SkillNodes.EMPTY : n;
	}

	public static int level(final Player player) {
		return curve().levelFor(progress(player).xp());
	}

	public static int attributePoints(final Player player, final Attr attr) {
		return progress(player).points(attr);
	}

	public static double effective(final Player player, final Attr attr) {
		return Attr.effective(attributePoints(player, attr), JourneymanConfig.get().attributeSoftCap);
	}

	public static int skillPointsAvailable(final Player player) {
		return Math.max(0, level(player) - progress(player).spentPoints());
	}

	public static int abilityPointsEarned(final int level) {
		JourneymanConfig c = JourneymanConfig.get();
		return (level / c.abilityPointInterval) * c.abilityPointsPerInterval;
	}

	public static int abilityPointsEarned(final Player player) {
		return abilityPointsEarned(level(player)) + Math.max(0, progress(player).bonusAbilityPoints());
	}

	public static int abilityPointsAvailable(final Player player) {
		int earned = abilityPointsEarned(player);
		return Math.max(0, earned - AbilityTree.get().spent(nodes(player).ids()));
	}

	public static double stat(final Player player, final Stat stat) {
		return nodes(player).stat(stat);
	}

	public static boolean hasAbility(final Player player, final AbilityId ability) {
		return nodes(player).hasAbility(ability);
	}

	public static boolean hasMod(final Player player, final AbilityId ability, final String mod) {
		return nodes(player).hasMod(ability, mod);
	}
}
