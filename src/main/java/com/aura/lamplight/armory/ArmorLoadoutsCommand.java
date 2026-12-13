package com.aura.lamplight.armory;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ArmorLoadoutsCommand {
	private static final int MAX_NAME_LENGTH = 32;

	private ArmorLoadoutsCommand() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(Commands.literal("loadout")
						.then(Commands.literal("list").executes(ArmorLoadoutsCommand::list))
						.then(Commands.literal("rename")
								.then(Commands.argument("loadout", IntegerArgumentType.integer(1, ArmorLoadouts.COUNT))
										.then(Commands.argument("name", StringArgumentType.greedyString())
												.executes(ArmorLoadoutsCommand::rename))))));
	}

	private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ArmorLoadouts.Data data = ArmorLoadouts.get(player);
		context.getSource().sendSuccess(
				() -> Component.translatable("message.lamplight.loadout.list.header"), false);
		for (int i = 0; i < ArmorLoadouts.COUNT; i++) {
			int number = i + 1;
			ArmorLoadout loadout = data.loadout(i);
			boolean active = data.active() == i;
			context.getSource().sendSuccess(() -> Component.translatable(
					"message.lamplight.loadout.list.entry",
					active ? "-> " : "   ",
					number,
					loadout.name()), false);
		}
		return ArmorLoadouts.COUNT;
	}

	private static int rename(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		int index = IntegerArgumentType.getInteger(context, "loadout") - 1;
		String name = StringArgumentType.getString(context, "name").strip();

		if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
			context.getSource().sendFailure(Component.translatable("message.lamplight.loadout.name_invalid",
					MAX_NAME_LENGTH));
			return 0;
		}

		ArmorLoadouts.rename(player, index, name);
		int number = index + 1;
		context.getSource().sendSuccess(() -> Component.translatable(
				"message.lamplight.loadout.renamed", number, name), false);
		return 1;
	}
}
