package com.aura.lamplight.journeyman.skill;

import com.aura.lamplight.challenge.ChallengeAdvancements;
import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.JourneymanConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

public final class Milestones {
	private Milestones() {
	}

	public record Result(int points, int completedAdvancements, int completedTrees) {
	}

	public static Result evaluate(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return new Result(0, 0, 0);
		}
		ServerAdvancementManager manager = server.getAdvancements();
		Map<String, int[]> trees = new HashMap<>();
		int completed = 0;
		for (AdvancementHolder holder : manager.getAllAdvancements()) {
			Identifier id = holder.id();
			if (!Journeyman.MOD_ID.equals(id.getNamespace())) {
				continue;
			}
			String path = id.getPath();
			if (path.startsWith("recipes/") || ChallengeAdvancements.NOT_MILESTONES.contains(id)) {
				continue;
			}
			int slash = path.indexOf('/');
			String tree = slash < 0 ? path : path.substring(0, slash);
			int[] counts = trees.computeIfAbsent(tree, key -> new int[2]);
			counts[0]++;
			if (player.getAdvancements().getOrStartProgress(holder).isDone()) {
				counts[1]++;
				completed++;
			}
		}

		int completedTrees = 0;
		for (int[] counts : trees.values()) {
			if (counts[0] > 0 && counts[1] >= counts[0]) {
				completedTrees++;
			}
		}

		JourneymanConfig config = JourneymanConfig.get();
		int points = completed / config.advancementPointsPerMilestone
			+ completedTrees * config.advancementPointsPerTree;
		return new Result(Math.min(config.advancementPointsCap, Math.max(0, points)), completed, completedTrees);
	}

	public static void sync(final ServerPlayer player) {
		SkillProgress progress = Skills.progress(player);
		int earned = evaluate(player).points();
		int previous = progress.bonusAbilityPoints();
		if (earned == previous) {
			return;
		}
		player.setAttached(SkillAttachments.PROGRESS, progress.withBonusAbilityPoints(earned));
		if (earned > previous) {
			player.sendSystemMessage(Component.translatable("journeyman.message.advancement_points",
				earned - previous, earned).withStyle(ChatFormatting.AQUA));
		}
	}
}
