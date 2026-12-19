package com.aura.lamplight.patchwork.sit;

import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

public final class SitCommand {
    private SitCommand() {}

    public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sit")
            .executes(SitCommand::sitRandom)
            .then(Commands.argument("animation", StringArgumentType.string())
                .suggests((context, builder) -> {
                    for (Identifier id : PlayerAnimationTracker.sitAnimationIds()) {
                        builder.suggest(id.getPath());
                    }
                    return builder.buildFuture();
                })
                .executes(SitCommand::sitWithAnimation)));
    }

    private static int sitRandom(final com.mojang.brigadier.context.CommandContext<CommandSourceStack> context)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (SitManager.isSitting(player)) {
            SitManager.stand(player);
            context.getSource().sendSuccess(() -> Component.literal("Stood up."), false);
            return 1;
        }
        if (!canSit(player)) {
            context.getSource().sendFailure(Component.literal("You cannot sit right now."));
            return 0;
        }

        Identifier animationId = SitManager.sit(player, null);
        context.getSource().sendSuccess(
            () -> Component.literal("Sitting with animation " + animationId), false);
        return 1;
    }

    private static int sitWithAnimation(final com.mojang.brigadier.context.CommandContext<CommandSourceStack> context)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String raw = StringArgumentType.getString(context, "animation");
        Identifier animationId = parseAnimation(raw);
        if (animationId == null) {
            context.getSource().sendFailure(Component.literal(
                "Unknown sit animation '" + raw + "'. Expected sit, sit2, or sit3."));
            return 0;
        }

        boolean wasSitting = SitManager.isSitting(player);
        if (!wasSitting && !canSit(player)) {
            context.getSource().sendFailure(Component.literal("You cannot sit right now."));
            return 0;
        }
        SitManager.sit(player, animationId);
        context.getSource().sendSuccess(
            () -> Component.literal((wasSitting ? "Changed sitting animation to " : "Sitting with animation ")
                + animationId), false);
        return 1;
    }

    private static boolean canSit(final ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
            && !player.isSleeping() && !player.isFallFlying() && !player.isAutoSpinAttack();
    }

    private static @Nullable Identifier parseAnimation(final String raw) {
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        Identifier parsed = Identifier.tryParse(value);
        if (parsed == null) {
            return null;
        }
        Identifier id;
        if (value.indexOf(':') < 0 || parsed.getNamespace().equals("minecraft")) {
            id = Identifier.fromNamespaceAndPath(Puppeteer.MOD_ID, parsed.getPath());
        } else {
            id = parsed;
        }
        return PlayerAnimationTracker.isSitAnimation(id) ? id : null;
    }
}
