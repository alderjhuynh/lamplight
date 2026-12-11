package com.aura.lamplight.almanac;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

public final class AlmanacGameRules {

    public static final GameRule<Boolean> SEASONS = Registry.register(
            BuiltInRegistries.GAME_RULE,
            Almanac.id("seasons"),
            new GameRule<>(
                    GameRuleCategory.UPDATES,
                    GameRuleType.BOOL,
                    BoolArgumentType.bool(),
                    GameRuleTypeVisitor::visitBoolean,
                    Codec.BOOL,
                    b -> b ? 1 : 0,
                    true,
                    FeatureFlagSet.of()));

    private static volatile boolean clientSeasons = true;

    private AlmanacGameRules() {
    }

    public static void init() {
    }

    public static boolean seasonsEnabled(final Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getGameRules().get(SEASONS);
        }
        return clientSeasons;
    }

    public static void setClientSeasons(final boolean enabled) {
        clientSeasons = enabled;
    }
}
