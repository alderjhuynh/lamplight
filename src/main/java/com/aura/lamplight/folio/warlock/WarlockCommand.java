package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class WarlockCommand {
    private WarlockCommand() {}

    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("warlock")
                .then(Commands.literal("info").executes(WarlockCommand::info))
                .then(Commands.literal("pact")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.argument("element", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            for (SpellSchool school : SpellSchool.values()) {
                                builder.suggest(school.id());
                            }
                            return builder.buildFuture();
                        })
                        .executes(WarlockCommand::pact)))
                .then(Commands.literal("break")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .executes(context -> {
                        Pacts.release(context.getSource().getPlayerOrException());
                        return 1;
                    }))
                .then(Commands.literal("devotion")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.literal("set")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                            .executes(WarlockCommand::devotion))))
                .then(Commands.literal("spells")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.argument("first", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            ServerPlayer player = context.getSource().getPlayer();
                            SpellSchool pact = player == null ? null : Warlocks.pact(player);
                            if (pact != null) {
                                Warlocks.spellsOf(pact).forEach(spell -> builder.suggest(spell.id().getPath()));
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> spells(context, false))
                        .then(Commands.argument("second", StringArgumentType.word())
                            .executes(context -> spells(context, true)))))));
    }

    private static int info(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            context.getSource().sendSuccess(() -> Component.translatable("command.lamplight.warlock.none"), false);
            return 1;
        }
        WarlockData.God god = Warlocks.current(player);
        context.getSource().sendSuccess(() -> Component.translatable("command.lamplight.warlock.info",
            God.name(pact), Component.translatable("rank.lamplight.warlock." + god.rank()),
            (int) god.devotion(), god.points() - DevotionTree.spent(pact, god.nodes()), god.points()), false);
        return 1;
    }

    private static int pact(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String name = StringArgumentType.getString(context, "element");
        for (SpellSchool school : SpellSchool.values()) {
            if (school.id().equals(name)) {
                if (Warlocks.pact(player) != school) {
                    Pacts.bind(player, school);
                }
                context.getSource().sendSuccess(
                    () -> Component.translatable("message.lamplight.pact.formed", God.name(school)), true);
                return 1;
            }
        }
        context.getSource().sendFailure(Component.translatable("command.lamplight.warlock.unknown", name));
        return 0;
    }

    private static int devotion(final CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!Warlocks.isWarlock(player)) {
            context.getSource().sendFailure(Component.translatable("command.lamplight.warlock.none"));
            return 0;
        }
        Devotion.set(player, IntegerArgumentType.getInteger(context, "amount"));
        return info(context);
    }

    private static int spells(final CommandContext<CommandSourceStack> context, final boolean two)
        throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!Warlocks.isWarlock(player)) {
            context.getSource().sendFailure(Component.translatable("command.lamplight.warlock.none"));
            return 0;
        }
        Identifier first = Folio.id(StringArgumentType.getString(context, "first"));
        List<Identifier> chosen = two
            ? List.of(first, Folio.id(StringArgumentType.getString(context, "second")))
            : List.of(first);
        Pacts.chooseSpells(player, chosen);
        return info(context);
    }
}
