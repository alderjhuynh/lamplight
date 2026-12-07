package com.aura.lamplight.apostasy.cataclysm;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

final class CataclysmCommand {
	private CataclysmCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cataclysm")
			.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
			.then(Commands.literal("sun").executes(context -> {
				boolean started = Cataclysm.explodeSun(context.getSource().getServer());
				reply(context.getSource(), started ? "exploding the sun" : "did you not watch it explode already?");
				return started ? 1 : 0;
			}))
			.then(Commands.literal("rift").executes(context -> {
				boolean opened = Cataclysm.openRift(context.getSource().getServer());
				reply(context.getSource(), opened ? "riftifying it." : "dude. look into the sky it's already there.");
				return opened ? 1 : 0;
			}))
			.then(Commands.literal("reset").executes(context -> {
				Cataclysm.reset(context.getSource().getServer());
				reply(context.getSource(), "resetting");
				return 1;
			}))
			.then(Commands.literal("status").executes(context -> {
				CataclysmSnapshot s = Cataclysm.serverSnapshot();
				long now = context.getSource().getServer().overworld().getGameTime();
				reply(context.getSource(), "sun: " + (s.sunExploded() ? "dead for " + (now - s.sunExplodedAt()) + " ticks" : "alive")
					+ " | rift: " + (s.riftOpen() ? "open for " + (now - s.riftOpenedAt()) + " ticks, growth "
					+ String.format("%.2f", s.riftGrowth(now)) + ", yaw " + Math.round(s.riftYaw()) + ", pitch " + Math.round(s.riftPitch()) : "closed"));
				return 1;
			}))
			.then(Commands.literal("sun_age").then(Commands.argument("ticks", LongArgumentType.longArg(0)).executes(context -> {
				Cataclysm.setSunAge(context.getSource().getServer(), LongArgumentType.getLong(context, "ticks"));
				reply(context.getSource(), "Sun age set.");
				return 1;
			})))
			.then(Commands.literal("rift_age").then(Commands.argument("ticks", LongArgumentType.longArg(0)).executes(context -> {
				Cataclysm.setRiftAge(context.getSource().getServer(), LongArgumentType.getLong(context, "ticks"));
				reply(context.getSource(), "Rift age set.");
				return 1;
			}))));
	}

	private static void reply(CommandSourceStack source, String message) {
		source.sendSuccess(() -> Component.literal(message), false);
	}
}
