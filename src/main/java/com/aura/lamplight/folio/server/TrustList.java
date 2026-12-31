package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.Folio;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class TrustList {
    private TrustList() {}

    private static final AttachmentType<List<String>> TRUSTED =
        AttachmentRegistry.<List<String>>builder()
            .persistent(Codec.STRING.listOf())
            .syncWith(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly())
            .copyOnDeath()
            .buildAndRegister(Folio.id("trusted_players"));

    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("trust")
                .requires(CommandSourceStack::isPlayer)
                .then(Commands.literal("list").executes(context -> list(context.getSource())))
                .then(Commands.literal("remove")
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> remove(context.getSource(), EntityArgument.getPlayer(context, "player")))))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(context -> add(context.getSource(), EntityArgument.getPlayer(context, "player"))))));
    }

    public static boolean trusts(final LivingEntity owner, final Entity other) {
        if (!(owner instanceof Player player) || other == owner) {
            return false;
        }
        List<String> ids = player.getAttached(TRUSTED);
        return ids != null && ids.contains(other.getUUID().toString());
    }

    private static Set<String> current(final ServerPlayer player) {
        List<String> ids = player.getAttached(TRUSTED);
        return ids == null ? new LinkedHashSet<>() : new LinkedHashSet<>(ids);
    }

    private static int add(final CommandSourceStack source, final ServerPlayer target) {
        ServerPlayer self = source.getPlayer();
        if (self == null) {
            return 0;
        }
        if (target == self) {
            source.sendFailure(Component.translatable("message.lamplight.trust.self"));
            return 0;
        }
        Set<String> ids = current(self);
        if (!ids.add(target.getUUID().toString())) {
            source.sendFailure(Component.translatable("message.lamplight.trust.already", target.getDisplayName()));
            return 0;
        }
        self.setAttached(TRUSTED, List.copyOf(ids));
        source.sendSuccess(() -> Component.translatable("message.lamplight.trust.added", target.getDisplayName())
            .withStyle(ChatFormatting.GOLD), false);
        target.sendSystemMessage(Component.translatable("message.lamplight.trust.notify", self.getDisplayName())
            .withStyle(ChatFormatting.GOLD));
        return 1;
    }

    private static int remove(final CommandSourceStack source, final ServerPlayer target) {
        ServerPlayer self = source.getPlayer();
        if (self == null) {
            return 0;
        }
        Set<String> ids = current(self);
        if (!ids.remove(target.getUUID().toString())) {
            source.sendFailure(Component.translatable("message.lamplight.trust.not_trusted", target.getDisplayName()));
            return 0;
        }
        self.setAttached(TRUSTED, List.copyOf(ids));
        source.sendSuccess(() -> Component.translatable("message.lamplight.trust.removed", target.getDisplayName()), false);
        return 1;
    }

    private static int list(final CommandSourceStack source) {
        ServerPlayer self = source.getPlayer();
        if (self == null) {
            return 0;
        }
        List<String> names = new ArrayList<>();
        for (String raw : current(self)) {
            String name = raw;
            try {
                UUID id = UUID.fromString(raw);
                ServerPlayer online = source.getServer().getPlayerList().getPlayer(id);
                if (online != null) {
                    name = online.getGameProfile().name();
                } else {
                    var cached = source.getServer().services().nameToIdCache().get(id);
                    if (cached.isPresent()) {
                        name = cached.get().name();
                    }
                }
            } catch (IllegalArgumentException ignored) {
            }
            names.add(name);
        }
        if (names.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("message.lamplight.trust.empty"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("message.lamplight.trust.list", String.join(", ", names)), false);
        return names.size();
    }
}
