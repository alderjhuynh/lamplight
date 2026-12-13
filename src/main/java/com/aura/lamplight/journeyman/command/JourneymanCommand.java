package com.aura.lamplight.journeyman.command;

import com.aura.lamplight.journeyman.gear.JourneymanComponents;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.AbilityManager;
import com.aura.lamplight.journeyman.gear.GearQuality;
import com.aura.lamplight.journeyman.gear.Quality;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.LevelCurve;
import com.aura.lamplight.journeyman.skill.Milestones;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.SkillProgress;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.AbilityTree;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class JourneymanCommand {
	private JourneymanCommand() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("journeyman")
				.then(Commands.literal("info").executes(JourneymanCommand::info))
				.then(Commands.literal("attribute")
					.then(Commands.argument("attribute", StringArgumentType.word())
						.suggests((context, builder) -> {
							for (Attr attr : Attr.values()) {
								builder.suggest(attr.id());
							}
							return builder.buildFuture();
						})
						.then(Commands.argument("points", IntegerArgumentType.integer(1))
							.executes(JourneymanCommand::allocate))))
				.then(Commands.literal("unlock")
					.then(Commands.argument("node", StringArgumentType.string())
						.suggests((context, builder) -> {
							for (var node : AbilityTree.get().all()) {
								builder.suggest(node.id());
							}
							return builder.buildFuture();
						})
						.executes(JourneymanCommand::unlock)))
				.then(Commands.literal("respec").executes(JourneymanCommand::respec))
				.then(Commands.literal("reload")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(JourneymanCommand::reload))
				.then(Commands.literal("xp")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.literal("set")
						.then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
							.executes(JourneymanCommand::setXp))))
				.then(Commands.literal("level")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.literal("set")
						.then(Commands.argument("level", IntegerArgumentType.integer(0))
							.executes(JourneymanCommand::setLevel))))
				.then(Commands.literal("quality")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.literal("set")
						.then(Commands.argument("quality", StringArgumentType.word())
							.suggests((context, builder) -> {
								for (Quality quality : Quality.values()) {
									builder.suggest(quality.id());
								}
								return builder.buildFuture();
							})
							.executes(JourneymanCommand::setQuality))))
				.then(Commands.literal("curve")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(JourneymanCommand::curve))
				.then(Commands.literal("tree")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.literal("validate").executes(JourneymanCommand::validateTree)))));
	}

	private static int info(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		LevelCurve curve = Skills.curve();
		SkillProgress progress = Skills.progress(player);
		int level = Skills.level(player);
		double into = curve.xpIntoLevel(progress.xp());
		double span = curve.xpSpanOfLevel(level);
		CommandSourceStack source = context.getSource();

		source.sendSuccess(() -> Component.literal("Journeyman — level " + level + '/'
			+ curve.maxLevel() + (span > 0 ? String.format(Locale.ROOT, " (%.0f/%.0f xp)", into, span) : " (max)"))
			.withStyle(ChatFormatting.GOLD), false);
		source.sendSuccess(() -> Component.literal("Skill points: " + Skills.skillPointsAvailable(player)
			+ "  |  ability points: " + Skills.abilityPointsAvailable(player)
			+ "  |  nodes: " + Skills.nodes(player).ids().size()), false);
		Milestones.Result milestones = Milestones.evaluate(player);
		source.sendSuccess(() -> Component.literal("Journey: " + milestones.completedAdvancements() + " advancements, "
			+ milestones.completedTrees() + " trees -> +" + milestones.points() + " ability points"), false);
		for (Attr attr : Attr.values()) {
			source.sendSuccess(() -> Component.literal("  " + attr.id() + ": " + Skills.attributePoints(player, attr)
				+ String.format(Locale.ROOT, " (effective %.1f)", Skills.effective(player, attr))), false);
		}
		AbilityManager.HudView hud = AbilityManager.hud(player);
		source.sendSuccess(() -> Component.literal("Active ability: "
			+ (hud == null ? "none" : hud.label().getString())), false);
		return level;
	}

	private static int allocate(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String attrId = StringArgumentType.getString(context, "attribute");
		int amount = IntegerArgumentType.getInteger(context, "points");
		Attr attr = Attr.byId(attrId);
		if (attr == null) {
			context.getSource().sendFailure(Component.literal("Unknown attribute: " + attrId));
			return 0;
		}
		int before = Skills.attributePoints(player, attr);
		if (!SkillManager.allocate(player, attr, amount)) {
			context.getSource().sendFailure(Component.literal("No skill points available."));
			return 0;
		}
		int gained = Skills.attributePoints(player, attr) - before;
		context.getSource().sendSuccess(() -> Component.literal("Spent " + gained + " point(s) on " + attr.id()
			+ "; now " + Skills.attributePoints(player, attr)), false);
		return gained;
	}

	private static int unlock(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String node = StringArgumentType.getString(context, "node");
		AbilityTree.Check check = SkillManager.unlock(player, node);
		if (check == AbilityTree.Check.OK) {
			context.getSource().sendSuccess(() -> Component.literal("Unlocked " + node), false);
			return 1;
		}
		context.getSource().sendFailure(Component.literal("Cannot unlock " + node + ": "
			+ check.name().toLowerCase(Locale.ROOT).replace('_', ' ')));
		return 0;
	}

	private static int respec(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		return SkillManager.selfRespec(context.getSource().getPlayerOrException()) ? 1 : 0;
	}

	private static int reload(final CommandContext<CommandSourceStack> context) {
		JourneymanConfig.reload();
		AbilityTree.reload();
		SkillManager.onConfigReload(context.getSource().getServer());
		context.getSource().sendSuccess(() -> Component.literal("Journeyman config and ability tree reloaded."), true);
		return 1;
	}

	private static int setXp(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		double xp = DoubleArgumentType.getDouble(context, "amount");
		SkillManager.setXp(player, xp);
		context.getSource().sendSuccess(() -> Component.literal("Set Skill XP to " + xp
			+ " (level " + Skills.level(player) + ')'), true);
		return Skills.level(player);
	}

	private static int setLevel(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		int level = IntegerArgumentType.getInteger(context, "level");
		LevelCurve curve = Skills.curve();
		int clamped = Math.max(0, Math.min(curve.maxLevel(), level));
		SkillManager.setXp(player, curve.xpForLevel(clamped));
		context.getSource().sendSuccess(() -> Component.literal("Set level to " + Skills.level(player)), true);
		return Skills.level(player);
	}

	private static int setQuality(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String qualityId = StringArgumentType.getString(context, "quality");
		Quality quality = null;
		for (Quality candidate : Quality.values()) {
			if (candidate.id().equals(qualityId)) {
				quality = candidate;
				break;
			}
		}
		if (quality == null) {
			context.getSource().sendFailure(Component.literal("Unknown quality: " + qualityId));
			return 0;
		}
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty()) {
			context.getSource().sendFailure(Component.literal("Hold the item to stamp."));
			return 0;
		}
		GearQuality gear = held.getOrDefault(JourneymanComponents.QUALITY, GearQuality.plain());
		held.set(JourneymanComponents.QUALITY, gear.withTier(quality));
		Quality stamped = quality;
		context.getSource().sendSuccess(() -> Component.literal("Stamped " + held.getHoverName().getString()
			+ " as " + stamped.id()), true);
		return 1;
	}

	private static int curve(final CommandContext<CommandSourceStack> context) {
		JourneymanConfig config = JourneymanConfig.get();
		LevelCurve curve = Skills.curve();
		CommandSourceStack source = context.getSource();
		source.sendSuccess(() -> Component.literal("Level curve (reference " + config.xpReferencePerMinute + " XP/min)")
			.withStyle(ChatFormatting.GOLD), false);
		for (int level : new int[] {1, 5, 10, 25, 50, 75, 100}) {
			if (level > curve.maxLevel()) {
				continue;
			}
			double xp = curve.xpForLevel(level);
			double hours = config.xpReferencePerMinute <= 0 ? 0 : xp / config.xpReferencePerMinute / 60.0;
			source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
				"  %3d: %,10.0f xp  (~%.1f h)", level, xp, hours)), false);
		}
		return curve.maxLevel();
	}

	private static int validateTree(final CommandContext<CommandSourceStack> context) {
		AbilityTree tree = AbilityTree.get();
		CommandSourceStack source = context.getSource();
		source.sendSuccess(() -> Component.literal("Ability tree: " + tree.size() + " nodes, total cost "
			+ tree.totalCost() + ", reachable " + tree.reachableIds().size()).withStyle(ChatFormatting.GOLD), false);
		if (tree.errors().isEmpty()) {
			source.sendSuccess(() -> Component.literal("  no validation errors").withStyle(ChatFormatting.GREEN), false);
			return 1;
		}
		for (String error : tree.errors()) {
			source.sendFailure(Component.literal("  " + error));
		}
		return 0;
	}
}
