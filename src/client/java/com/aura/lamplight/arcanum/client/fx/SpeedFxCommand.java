package com.aura.lamplight.arcanum.client.fx;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.BiConsumer;

final class SpeedFxCommand {
    private SpeedFxCommand() {
    }

    static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
            ClientCommands.literal("speedfx")
                .executes(context -> {
                    report(context.getSource());
                    return 1;
                })
                .then(ClientCommands.literal("on").executes(context -> {
                    setEnabled(true, context.getSource());
                    return 1;
                }))
                .then(ClientCommands.literal("off").executes(context -> {
                    setEnabled(false, context.getSource());
                    return 1;
                }))
                .then(ClientCommands.literal("toggle").executes(context -> {
                    setEnabled(!SpeedFxConfig.get().enabled, context.getSource());
                    return 1;
                }))
                .then(floatOption("intensity", 2.0F, (config, value) -> config.intensity = value))
                .then(floatOption("streaks", 1.0F, (config, value) -> config.streaks = value))
                .then(floatOption("blur", 1.0F, (config, value) -> config.blur = value))
                .then(ClientCommands.literal("wind")
                    .then(ClientCommands.argument("enabled", BoolArgumentType.bool())
                        .executes(context -> {
                            SpeedFxConfig config = SpeedFxConfig.get();
                            config.worldWind = BoolArgumentType.getBool(context, "enabled");
                            config.save();
                            context.getSource().sendFeedback(Component.literal(
                                "World wind streaks " + (config.worldWind ? "enabled" : "disabled")));
                            return 1;
                        })))
                .then(ClientCommands.literal("test")
                    .then(ClientCommands.argument("strength", FloatArgumentType.floatArg(0.0F, 1.5F))
                        .executes(context -> {
                            float value = FloatArgumentType.getFloat(context, "strength");
                            SpeedFx.setHold(value);
                            context.getSource().sendFeedback(Component.literal(value > 0.0F
                                ? String.format(Locale.ROOT, "Holding speed effect at %.2f (use 0 to release)", value)
                                : "Speed effect test released"));
                            return 1;
                        })))
        ));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> floatOption(
        final String name,
        final float max,
        final BiConsumer<SpeedFxConfig, Float> setter
    ) {
        return ClientCommands.literal(name)
            .then(ClientCommands.argument("value", FloatArgumentType.floatArg(0.0F, max))
                .executes(context -> {
                    SpeedFxConfig config = SpeedFxConfig.get();
                    setter.accept(config, FloatArgumentType.getFloat(context, "value"));
                    config.save();
                    context.getSource().sendFeedback(Component.literal(String.format(
                        Locale.ROOT, "Speed effect %s set to %.2f", name, FloatArgumentType.getFloat(context, "value"))));
                    return 1;
                }));
    }

    private static void setEnabled(final boolean enabled, final FabricClientCommandSource source) {
        SpeedFxConfig config = SpeedFxConfig.get();
        config.enabled = enabled;
        config.save();
        source.sendFeedback(Component.literal(
            enabled ? "Speed effects enabled" : "Speed effects disabled"
        ));
    }

    private static void report(final FabricClientCommandSource source) {
        SpeedFxConfig config = SpeedFxConfig.get();
        source.sendFeedback(Component.literal(String.format(
            Locale.ROOT,
            "Speed effects: %s, intensity %.2f, streaks %.2f, blur %.2f, world wind %s",
            config.enabled ? "enabled" : "disabled",
            config.clampedIntensity(),
            config.streaks,
            config.blur,
            config.worldWind ? "on" : "off"
        )));
        source.sendFeedback(Component.literal(
            "Usage: /speedfx on|off|toggle|intensity <0-2>|streaks <0-1>|blur <0-1>|wind <true|false>|test <0-1.5>"));
    }
}
